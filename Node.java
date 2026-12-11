import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;

public class Node {

    public static void main(String[] args) throws Exception {

        int id = Integer.parseInt(args[0]);
        int rounds = Integer.parseInt(args[1]);

        BufferedReader input = new BufferedReader(
                new InputStreamReader(System.in));

        PrintWriter output = new PrintWriter(System.out, true);

        for (int i = 0; i < rounds; i++) {

            String message = input.readLine();

            if (message == null) {
                break;
            }

            int token = Integer.parseInt(message);

            System.err.println("Node " + id + ": " + token);

            token++;

            Thread.sleep(500);

            output.println(token);
        }
    }
}