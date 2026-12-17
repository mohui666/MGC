use jni_sys::{jbyteArray, jclass, jintArray, JNIEnv, JNI_ABORT};
use serde::de::{DeserializeSeed, Error, MapAccess, SeqAccess, Visitor};
use serde::{Deserialize, Deserializer};
use std::collections::HashSet;
use std::ffi::CString;
use std::{fmt, ptr, slice};

// Retain JSON cell order, as Gson's LinkedHashMap does.
struct Cells(Vec<i32>);

impl Default for Cells {
    fn default() -> Self {
        Self(vec![0])
    }
}

struct PositionKey([i32; 3]);

impl<'de> Deserialize<'de> for PositionKey {
    fn deserialize<D: Deserializer<'de>>(deserializer: D) -> Result<Self, D::Error> {
        struct KeyVisitor;
        impl Visitor<'_> for KeyVisitor {
            type Value = PositionKey;
            fn expecting(&self, f: &mut fmt::Formatter) -> fmt::Result {
                f.write_str("(x, z, width)")
            }
            fn visit_str<E: Error>(self, key: &str) -> Result<Self::Value, E> {
                let cleaned = key.replace([' ', '(', ')'], "");
                let mut parts = cleaned.split(',');
                let mut xyz = [0; 3];
                for coordinate in &mut xyz {
                    *coordinate = parts
                        .next()
                        .ok_or_else(|| E::custom("GridPosition requires three integers"))?
                        .parse::<i32>()
                        .map_err(E::custom)?;
                }
                if parts.next().is_some() {
                    return Err(E::custom("GridPosition requires three integers"));
                }
                Ok(PositionKey(xyz))
            }
        }
        deserializer.deserialize_str(KeyVisitor)
    }
}

// Append group IDs directly to the packed output instead of allocating a Vec per cell.
struct Groups<'a>(&'a mut Vec<i32>);

impl<'de> DeserializeSeed<'de> for Groups<'_> {
    type Value = ();
    fn deserialize<D: Deserializer<'de>>(self, deserializer: D) -> Result<(), D::Error> {
        deserializer.deserialize_seq(self)
    }
}

impl<'de> Visitor<'de> for Groups<'_> {
    type Value = ();
    fn expecting(&self, f: &mut fmt::Formatter) -> fmt::Result {
        f.write_str("group IDs")
    }
    fn visit_seq<S: SeqAccess<'de>>(self, mut seq: S) -> Result<(), S::Error> {
        let offset = self.0.len();
        self.0.push(0);
        while let Some(id) = seq.next_element::<i32>()? {
            self.0.push(id);
        }
        self.0[offset] = count(self.0.len() - offset - 1).map_err(S::Error::custom)?;
        Ok(())
    }
}

impl<'de> Deserialize<'de> for Cells {
    fn deserialize<D: Deserializer<'de>>(deserializer: D) -> Result<Self, D::Error> {
        struct CellVisitor;
        impl<'de> Visitor<'de> for CellVisitor {
            type Value = Cells;
            fn expecting(&self, f: &mut fmt::Formatter) -> fmt::Result {
                f.write_str("a scene-grid cell map")
            }
            fn visit_map<M: MapAccess<'de>>(self, mut map: M) -> Result<Cells, M::Error> {
                let mut cells = vec![0];
                let mut seen = HashSet::new();
                while let Some(PositionKey(xyz)) = map.next_key()? {
                    if !seen.insert(xyz) {
                        return Err(M::Error::custom("Duplicate GridPosition"));
                    }
                    cells.extend_from_slice(&xyz);
                    map.next_value_seed(Groups(&mut cells))?;
                    cells[0] = cells[0]
                        .checked_add(1)
                        .ok_or_else(|| M::Error::custom("Too many grid cells"))?;
                }
                Ok(Cells(cells))
            }
        }
        deserializer.deserialize_map(CellVisitor)
    }
}

#[derive(Deserialize)]
struct Grid {
    #[serde(default)]
    grid: Cells,
}

fn decode(json: &[u8]) -> Result<Vec<i32>, String> {
    let grids: Vec<Grid> = serde_json::from_slice(json).map_err(|e| e.to_string())?;
    let mut result = Vec::with_capacity(1 + grids.iter().map(|g| g.grid.0.len()).sum::<usize>());
    result.push(count(grids.len())?);
    for grid in grids {
        result.extend(grid.grid.0);
    }
    count(result.len())?;
    Ok(result)
}

fn count(length: usize) -> Result<i32, String> {
    i32::try_from(length).map_err(|_| "Scene grid exceeds Java array capacity".into())
}

/// The JVM supplies valid JNI function pointers and byte-array handles. Java owns all arrays;
/// GetByteArrayElements permits Rust allocations (unlike a JNI critical region).
#[no_mangle]
pub unsafe extern "system" fn Java_emu_grasscutter_utils_NativeSceneGrid_decodeNative(
    env: *mut JNIEnv,
    _class: jclass,
    json: jbyteArray,
) -> jintArray {
    let jni = &**env;
    let length = jni.GetArrayLength.unwrap()(env, json) as usize;
    let bytes = jni.GetByteArrayElements.unwrap()(env, json, ptr::null_mut());
    if bytes.is_null() {
        return ptr::null_mut(); // JVM has a pending allocation exception.
    }
    let decoded = decode(slice::from_raw_parts(bytes.cast::<u8>(), length));
    jni.ReleaseByteArrayElements.unwrap()(env, json, bytes, JNI_ABORT);
    match decoded {
        Ok(values) => {
            let array = jni.NewIntArray.unwrap()(env, values.len() as i32);
            if !array.is_null() {
                jni.SetIntArrayRegion.unwrap()(env, array, 0, values.len() as i32, values.as_ptr());
            }
            array
        }
        Err(error) => {
            let class = jni.FindClass.unwrap()(env, c"java/io/IOException".as_ptr());
            if !class.is_null() {
                let message = CString::new(error.replace('\0', "\\0")).unwrap();
                jni.ThrowNew.unwrap()(env, class, message.as_ptr());
            }
            ptr::null_mut()
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn keeps_levels_cells_and_groups_in_order() {
        assert_eq!(
            decode(br#"[{"grid":{"(-2, 3, 20)":[123,123,456],"(0, 0, 20)":[]}},{"grid":{}}]"#)
                .unwrap(),
            vec![2, 2, -2, 3, 20, 3, 123, 123, 456, 0, 0, 20, 0, 0]
        );
    }

    #[test]
    fn rejects_malformed_coordinates_and_duplicate_cells() {
        for json in [
            r#"[{"grid":{"(1,2)":[]}}]"#,
            r#"[{"grid":{"(1,2,3)":[],"(1, 2, 3)":[]}}]"#,
            r#"[{"grid":{"(2147483648,0,20)":[]}}]"#,
            "[",
        ] {
            assert!(decode(json.as_bytes()).is_err(), "{json}");
        }
    }
}
