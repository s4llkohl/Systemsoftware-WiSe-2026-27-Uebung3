
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.UUID;

public class Node {

    public static void main(String[] args) throws IOException, InterruptedException {

        String id = UUID.randomUUID().toString();
        int max = Integer.parseInt(args[0]);

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(System.in)
        );

        String input;

        while ((input = reader.readLine()) != null) {

            int token = Integer.parseInt(input);

            System.err.println(
                    "Node " + id + " empfaengt Token: " + token
            );

            Thread.sleep(100);

            token++;

            if (token >= max) {
                System.err.println("Maximale Anzahl erreicht.");
                break;
            }

            System.out.println(token);
            System.out.flush();
        }
    }
}
