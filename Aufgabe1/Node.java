import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class Node {
    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            System.err.println("Aufruf: java Node <ID> <maximale Durchläufe>");
            System.exit(1);
        }

        String id = args[0];
        int maxDurchlaeufe = Integer.parseInt(args[1]);
        BufferedReader eingabe = new BufferedReader(new InputStreamReader(System.in));

        for (int i = 0; i < maxDurchlaeufe; i++) {
            String zeile = eingabe.readLine();
            if (zeile == null) {
                return;
            }

            int token = Integer.parseInt(zeile.trim());
            System.err.println("Node " + id + ": Token " + token);
            System.out.println(token + 1);
        }
    }
}

// javac -encoding UTF-8 Node.java echo 4 | java Node A 1 | java Node B 1
