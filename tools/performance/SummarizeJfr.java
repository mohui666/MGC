import java.nio.file.Path;
import java.util.*;
import jdk.jfr.consumer.*;

/** CPU execution samples only: native socket waits are not CPU hotspots. */
public class SummarizeJfr {
    public static void main(String[] args) throws Exception {
        var leaves = new HashMap<String, Integer>();
        var inclusive = new HashMap<String, Integer>();
        long total = 0;
        try (var recording = new RecordingFile(Path.of(args[0]))) {
            while (recording.hasMoreEvents()) {
                var event = recording.readEvent();
                if (!event.getEventType().getName().equals("jdk.ExecutionSample")) continue;
                var stack = event.getStackTrace();
                if (stack == null || stack.getFrames().isEmpty()) continue;
                total++;
                var seen = new HashSet<String>();
                boolean first = true;
                for (var frame : stack.getFrames()) {
                    var method = frame.getMethod();
                    String name = method.getType().getName() + "." + method.getName();
                    if (first) leaves.merge(name, 1, Integer::sum);
                    first = false;
                    if (name.startsWith("emu.grasscutter.") && seen.add(name))
                        inclusive.merge(name, 1, Integer::sum);
                }
            }
        }
        System.out.println("CPU execution samples=" + total);
        print("Leaf", leaves, total);
        print("Application inclusive (overlapping)", inclusive, total);
    }

    private static void print(String title, Map<String, Integer> values, long total) {
        System.out.println(title);
        values.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(25).forEach(e -> System.out.printf(Locale.ROOT, "%7d %6.2f%% %s%n",
                        e.getValue(), 100.0 * e.getValue() / Math.max(1, total), e.getKey()));
    }
}
