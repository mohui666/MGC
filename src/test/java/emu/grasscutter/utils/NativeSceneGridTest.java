package emu.grasscutter.utils;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import emu.grasscutter.data.server.Grid;
import emu.grasscutter.game.world.GridPosition;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NativeSceneGridTest {
    @Test
    void coordinatesDoNotAllCollide() {
        var hashes = new java.util.HashSet<Integer>();
        for (int x = -50; x < 50; x++) hashes.add(new GridPosition(x, 3, 20).hashCode());
        assertEquals(100, hashes.size());
        assertEquals(new GridPosition(1, 2, 20), new GridPosition(1, 2, 20));
    }

    @Test
    void nativeMatchesGsonAndKeepsCellOrder() throws Exception {
        assumeTrue(NativeSceneGrid.isEnabled());
        String json = "[{\"grid\":{\"(-1, 2, 20)\":[123,123,456],\"(0,0,20)\":[]}},{\"grid\":{}}]";
        assertEquivalent(JsonUtils.loadToList(new StringReader(json), Grid.class),
                NativeSceneGrid.decode(json.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void nativeMatchesEveryInstalledCache() throws Exception {
        assumeTrue(NativeSceneGrid.isEnabled());
        assumeTrue(Files.isDirectory(Path.of("cache")));
        try (var paths = Files.newDirectoryStream(Path.of("cache"), "scene*_grid.json")) {
            for (var path : paths) assertEquivalent(JsonUtils.loadToList(path, Grid.class), NativeSceneGrid.load(path));
        }
    }

    @Test
    void invalidNativeInputRaisesIOException() {
        assumeTrue(NativeSceneGrid.isEnabled());
        for (String json : List.of("[", "[{\"grid\":{\"(1,2)\":[]}}]",
                "[{\"grid\":{\"(1,2,3)\":[],\"(1, 2, 3)\":[]}}]")) {
            assertThrows(IOException.class, () -> NativeSceneGrid.decode(json.getBytes(StandardCharsets.UTF_8)));
        }
    }

    private static void assertEquivalent(List<Grid> expected, List<Grid> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).grid, actual.get(i).grid);
            assertEquals(new ArrayList<>(expected.get(i).grid.keySet()), new ArrayList<>(actual.get(i).grid.keySet()));
        }
    }
}
