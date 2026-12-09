import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Main {
    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length != 2) {
            System.err.println("Usage: java Main <initial-token> <max-iterations>");
            System.exit(1);
        }

        long initialToken;
        int maxIterations;
        try {
            initialToken = Long.parseLong(args[0]);
            maxIterations = Integer.parseInt(args[1]);
            if (maxIterations < 1) {
                throw new NumberFormatException("max-iterations must be positive");
            }
        } catch (NumberFormatException exception) {
            System.err.println("The token must be an integer and max-iterations must be positive.");
            System.exit(1);
            return;
        }

        String javaExecutable = new File(
                new File(System.getProperty("java.home"), "bin"),
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java"
        ).getPath();
        String classPath = System.getProperty("java.class.path");
        List<ProcessBuilder> builders = new ArrayList<>();

        for (int iteration = 1; iteration <= maxIterations; iteration++) {
            builders.add(new ProcessBuilder(
                    javaExecutable,
                    "-cp",
                    classPath,
                    "Node",
                    UUID.randomUUID().toString(),
                    Integer.toString(iteration),
                    Integer.toString(maxIterations)
            ).redirectError(ProcessBuilder.Redirect.INHERIT));
        }

        List<Process> processes = ProcessBuilder.startPipeline(builders);
        Process first = processes.get(0);
        Process last = processes.get(processes.size() - 1);

        try (Writer input = new OutputStreamWriter(first.getOutputStream(), StandardCharsets.UTF_8)) {
            input.write(Long.toString(initialToken));
            input.write('\n');
        }

        String finalToken;
        try (BufferedReader output = new BufferedReader(
                new InputStreamReader(last.getInputStream(), StandardCharsets.UTF_8))) {
            finalToken = output.readLine();
        }

        for (Process process : processes) {
            if (process.waitFor() != 0) {
                throw new IllegalStateException("A Node process exited with an error.");
            }
        }

        if (finalToken == null) {
            throw new IllegalStateException("The final Node process did not return a token.");
        }
        System.out.println("Final token: " + finalToken);
    }
}
