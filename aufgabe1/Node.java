package aufgabe1;

import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.BufferedReader;
import java.io.IOException;

public class Node{

    private final BufferedReader in;
    private final PrintStream out;
    private final int id;
    private final int maxRuns;
    private final long delayMillis;

    public Node(int id, int maxRuns, long delayMillis) {
        this.id = id;
        this.maxRuns = maxRuns;
        this.in = new BufferedReader(new InputStreamReader(System.in));
        this.out = System.out;
        this.delayMillis = delayMillis;
    }

    public void run() throws IOException, InterruptedException {

        for (int i = 0; i < maxRuns; i++) {
            Integer token = receiveToken();
            if (token == null) {
                log("Die Eingabe-Pipe ist geschlossen. Bitte beende das Programm.");
                return;
            }
            log("Durchlauf %d von %d, Token: %d", i, maxRuns, token);
            pause();
            sendToken(token + 1);
        }
        log("Alle Durchlaeufe sind erledigt. Bitte beende das Programm.");
        out.close();

    }

    private Integer receiveToken() throws IOException {

        String line = in.readLine();

        if (line == null) {
            return null;
        }

        return Integer.parseInt(line.trim());
    }

    private void sendToken(int token) throws IOException {
        out.println(token);
        out.flush();
    }

    private void pause() throws IOException, InterruptedException {
        if (delayMillis > 0) Thread.sleep(delayMillis);
    }

    private void log(String format, Object... args) {
        String message = String.format(format, args);
        System.err.println("[Node: " + id + " | PID: " + ProcessHandle.current().pid() + "] " + message);
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        Node node = new Node(Integer.parseInt(args[0]), Integer.parseInt(args[1]), Long.parseLong(args[2]));
        node.run();
    }

}