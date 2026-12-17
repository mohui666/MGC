package emu.grasscutter.utils;

import emu.grasscutter.data.server.Grid;
import emu.grasscutter.game.world.GridPosition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

/** Rust decoder for the existing scene-grid JSON cache. Enable with an explicit library path. */
public final class NativeSceneGrid {
    private static final boolean ENABLED;

    static {
        String library = System.getProperty("astaps.rustSceneGrid");
        ENABLED = library != null;
        if (ENABLED) System.load(Path.of(library).toAbsolutePath().toString());
    }

    private NativeSceneGrid() {}

    public static boolean isEnabled() {
        return ENABLED;
    }

    public static List<Grid> load(Path path) throws IOException {
        return decode(Files.readAllBytes(path));
    }

    public static List<Grid> decode(byte[] json) throws IOException {
        if (!ENABLED) throw new IllegalStateException("astaps.rustSceneGrid is not configured");
        int[] data = decodeNative(Objects.requireNonNull(json));
        int cursor = 0;
        int levels = data[cursor++];
        var result = new ArrayList<Grid>(levels);
        for (int level = 0; level < levels; level++) {
            var grid = new Grid();
            int cells = data[cursor++];
            grid.grid = new LinkedHashMap<>((int) Math.min(Integer.MAX_VALUE, cells * 4L / 3 + 1));
            for (int cell = 0; cell < cells; cell++) {
                var position = new GridPosition(data[cursor++], data[cursor++], data[cursor++]);
                int count = data[cursor++];
                var groups = new LinkedHashSet<Integer>((int) Math.min(Integer.MAX_VALUE, count * 4L / 3 + 1));
                for (int group = 0; group < count; group++) groups.add(data[cursor++]);
                grid.grid.put(position, groups);
            }
            result.add(grid);
        }
        return result;
    }

    private static native int[] decodeNative(byte[] json) throws IOException;
}
