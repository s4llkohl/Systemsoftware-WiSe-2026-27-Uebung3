import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.io.PrintWriter;

public class ProcessRing {

    public static void main(String[] args) throws Exception {

        int numberOfNodes = 4;
        int maxRounds = 10;

        List<ProcessBuilder> builders = new ArrayList<>();

        for (int i = 1; i <= numberOfNodes; i++) {

            ProcessBuilder builder = new ProcessBuilder(
                    "java", "Node",
                    String.valueOf(i),
                    String.valueOf(maxRounds)
            );

            builder.redirectError(ProcessBuilder.Redirect.INHERIT);

            builders.add(builder);
        }

        List<Process> processes =
                ProcessBuilder.startPipeline(builders);

        Process first = processes.get(0);
        Process last = processes.get(numberOfNodes - 1);

        PrintWriter writer =
                new PrintWriter(first.getOutputStream(), true);

        Scanner reader =
                new Scanner(last.getInputStream());

        // Initialen Token einspeisen
        writer.println(0);

        for (int i = 0; i < maxRounds; i++) {

            int token = reader.nextInt();

            Thread.sleep(1000);

            if (i < maxRounds - 1) {
                writer.println(token);
            }
        }

        writer.close();
        reader.close();

        for (Process process : processes) {
            process.waitFor();
        }
    }
}
