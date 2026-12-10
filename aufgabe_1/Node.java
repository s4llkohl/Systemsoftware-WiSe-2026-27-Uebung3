import java.io.BufferedReader;
import java.io.InputStreamReader;

public class Node {
    public static void main(String[] args) throws Exception {
        int id = Integer.parseInt(args[0]);
        int maxDurchlaeufe = Integer.parseInt(args[1]);

        BufferedReader pipeIn = new BufferedReader(new InputStreamReader(System.in));

        for (int i = 0; i < maxDurchlaeufe; i++) {
            String line = pipeIn.readLine();
            if (line == null) break;
            int token = Integer.parseInt(line.trim());

            System.err.println("Node " + id + " | Durchlauf " + (i + 1) + " | Token empfangen: " + token);

            Thread.sleep(1000);

            token++;

            System.out.println(token);
            System.out.flush();
        }

        System.err.println("Node " + id + " beendet sich.");
    }
}