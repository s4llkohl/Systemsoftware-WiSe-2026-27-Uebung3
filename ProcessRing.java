import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;

public class ProcessRing {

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
                    "Node",
                    String.valueOf(i),
                    String.valueOf(rounds)
            );

            builder.redirectError(ProcessBuilder.Redirect.INHERIT);

            nodes[i] = builder.start();

            readers[i] = new BufferedReader(
                    new InputStreamReader(nodes[i].getInputStream()));

            writers[i] = new PrintWriter(
                    nodes[i].getOutputStream(), true);
        }

        writers[0].println(0);

        int token = 0;

        for (int round = 0; round < rounds; round++) {

            for (int i = 0; i < numberOfNodes; i++) {

                token = Integer.parseInt(readers[i].readLine());

                int next = (i + 1) % numberOfNodes;

                if (round < rounds - 1 || i < numberOfNodes - 1) {
                    writers[next].println(token);
                }
            }
        }

        for (int i = 0; i < numberOfNodes; i++) {
            writers[i].close();
            nodes[i].waitFor();
            readers[i].close();
        }

        System.out.println("Finaler Token: " + token);
    }
}