import emu.grasscutter.data.server.Grid;
import emu.grasscutter.utils.JsonUtils;
import emu.grasscutter.utils.NativeSceneGrid;
import java.nio.file.*;
import java.util.*;
import java.lang.management.ManagementFactory;

/** Run in separate JVMs with original/fixed GridPosition classes; includes file IO and JNI. */
public class SceneGridBenchmark {
    private static volatile Object consumed;

    public static void main(String[] args) throws Exception {
        String mode = args[0];
        Path path = Path.of(args[1]);
        int warmups = Integer.parseInt(args[2]);
        int rounds = Integer.parseInt(args[3]);
        for (int i = 0; i < warmups; i++) consumed = load(mode, path);
        var bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        var times = new double[rounds];
        var allocations = new long[rounds];
        for (int i = 0; i < rounds; i++) {
            long allocated = bean.getThreadAllocatedBytes(Thread.currentThread().threadId());
            long start = System.nanoTime();
            var grids = load(mode, path);
            times[i] = (System.nanoTime() - start) / 1e6;
            allocations[i] = bean.getThreadAllocatedBytes(Thread.currentThread().threadId()) - allocated;
            consumed = grids;
            System.out.printf(Locale.ROOT, "round,%s,%d,%.3f,%d%n", mode, i, times[i], allocations[i]);
        }
        Arrays.sort(times);
        Arrays.sort(allocations);
        System.out.printf(Locale.ROOT, "median,%s,%.3f,%d%n", mode, times[rounds / 2], allocations[rounds / 2]);
        System.out.println("Java=" + System.getProperty("java.runtime.version"));
    }

    private static List<Grid> load(String mode, Path path) throws Exception {
        return mode.equals("rust") ? NativeSceneGrid.load(path) : JsonUtils.loadToList(path, Grid.class);
    }
}
