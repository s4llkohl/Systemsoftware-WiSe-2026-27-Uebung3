import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

public class Node {
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--ring")) {
            runRing(args);
            return;
        }

        if (args.length != 3) {
            System.err.println("Usage: java Node <id> <iteration> <max-iterations>");
            System.exit(1);
        }

        String id = args[0];
        int iteration = Integer.parseInt(args[1]);
        int maxIterations = Integer.parseInt(args[2]);
        if (iteration < 1 || maxIterations < iteration) {
            throw new IllegalArgumentException("Invalid iteration count.");
        }

        BufferedReader input = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String line = input.readLine();
        if (line == null) {
            throw new IllegalStateException("No token was received through the input pipe.");
        }

        long token = Long.parseLong(line);
        System.err.println("Node " + id + " received token " + token
                + " (iteration " + iteration + "/" + maxIterations + ")");

        long incrementedToken = Math.addExact(token, 1);
        PrintWriter output = new PrintWriter(System.out, true);
        output.println(incrementedToken);
    }

    private static void runRing(String[] args) throws Exception {
        if (args.length != 4) {
            System.err.println("Usage: java Node --ring <id> <iterations> <sleep-ms>");
            System.exit(1);
        }

        String id = args[1];
        int iterations = Integer.parseInt(args[2]);
        long sleepMillis = Long.parseLong(args[3]);
        if (iterations < 1 || sleepMillis < 0) {
            throw new IllegalArgumentException("Iterations must be positive and sleep-ms non-negative.");
        }

        BufferedReader input = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8));
        PrintWriter output = new PrintWriter(System.out, true);
        for (int iteration = 1; iteration <= iterations; iteration++) {
            String line = input.readLine();
            if (line == null) {
                throw new IllegalStateException("No token was received through the input pipe.");
            }

            long token = Long.parseLong(line);
            System.err.println("Node " + id + " received token " + token
                    + " (iteration " + iteration + "/" + iterations + ")");
            output.println(Math.addExact(token, 1));
            if (sleepMillis > 0) {
                Thread.sleep(sleepMillis);
            }
        }
    }
}
