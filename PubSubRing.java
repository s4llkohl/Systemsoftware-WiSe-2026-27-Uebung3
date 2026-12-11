import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;

public class PubSubRing {

    public static void main(String[] args) throws Exception {

        int numberOfNodes = 4;
        int rounds = 10;

        Process[] nodes = new Process[numberOfNodes];
        BufferedReader[] readers = new BufferedReader[numberOfNodes];
        PrintWriter[] writers = new PrintWriter[numberOfNodes];

        for (int i = 0; i < numberOfNodes; i++) {

            ProcessBuilder builder = new ProcessBuilder(
                    "java",
                    "-cp",
                    System.getProperty("java.class.path"),
                    "PubSubNode",
                    String.valueOf(i),
                    String.valueOf(numberOfNodes),
                    String.valueOf(rounds)
            );

            builder.redirectError(ProcessBuilder.Redirect.INHERIT);

            nodes[i] = builder.start();

            readers[i] = new BufferedReader(
                    new InputStreamReader(nodes[i].getInputStream()));

            writers[i] = new PrintWriter(
                    nodes[i].getOutputStream(), true);
        }

        for (int i = 0; i < numberOfNodes; i++) {

            if (!"READY".equals(readers[i].readLine())) {
                throw new IllegalStateException("Node nicht bereit.");
            }
        }

        for (int i = 0; i < numberOfNodes; i++) {
            writers[i].println("START");
        }

        for (int i = 0; i < numberOfNodes; i++) {

            nodes[i].waitFor();

            writers[i].close();
            readers[i].close();
        }
    }
}