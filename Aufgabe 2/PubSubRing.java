import java.util.ArrayList;
import java.util.List;

public class PubSubRing {
    public static void main(String[] args) throws Exception {
        int n = 4;
        int rounds = 5;

        List<Process> procs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            procs.add(new ProcessBuilder("java", "-cp", System.getProperty("java.class.path"),
                    "PubSubNode", String.valueOf(i), String.valueOf(n), String.valueOf(rounds))
                    .inheritIO().start());
        }

        for (Process p : procs) {
            p.waitFor();
        }
    }
}
