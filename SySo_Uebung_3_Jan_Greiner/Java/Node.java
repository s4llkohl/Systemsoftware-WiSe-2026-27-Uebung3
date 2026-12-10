import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class Node {

    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length < 2 || args.length > 3) {
            System.err.println("Aufruf: java Node <ID> <max. Durchläufe> [Pause in ms]");
            System.exit(1);
        }

        int id = Integer.parseInt(args[0]);
        int maxRuns = Integer.parseInt(args[1]);
        long pause = args.length == 3 ? Long.parseLong(args[2]) : 0;

        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));

        for (int run = 0; run < maxRuns; run++) {
            String line = in.readLine();                          // 1. Token empfangen (blockiert, bis Daten da sind)
            if (line == null) {
                break;
            }
            int token = Integer.parseInt(line.trim());

            System.err.println("Node " + id + ": Token = " + token);

            token++;

            if (pause > 0) {
                Thread.sleep(pause);
            }

            System.out.println(token);
            System.out.flush();
        }
    }
}