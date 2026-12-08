import java.util.ArrayList;
import java.util.List;

public class PubSubRing {

    public static void main(String[] args) throws Exception {

        int numberOfNodes = 4;
        int maxRounds = 10;

        List<Process> processes = new ArrayList<>();

        for (int i = 1; i <= numberOfNodes; i++) {

            int previousId = (i == 1) ? numberOfNodes : i - 1;

            ProcessBuilder builder = new ProcessBuilder(
                    "java",
                    "-cp",
                    System.getProperty("java.class.path"),
                    "PubSubNode",
                    String.valueOf(i),
                    String.valueOf(previousId),
                    String.valueOf(maxRounds)
            );

            builder.inheritIO();

            processes.add(builder.start());
        }

        for (Process process : processes) {
            process.waitFor();
        }
    }
}
