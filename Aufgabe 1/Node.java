import java.io.BufferedReader;
import java.io.InputStreamReader;

public class Node {
    public static void main(String[] args) throws Exception {
        int id = Integer.parseInt(args[0]);
        int maxRounds = Integer.parseInt(args[1]);
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));

        for (int i = 0; i < maxRounds; i++) {
            int token = Integer.parseInt(in.readLine());
            System.err.println("Node " + id + " hat Token " + token);
            Thread.sleep(500);
            System.out.println(token + 1);
            System.out.flush();
        }
    }
}
