package aufgabe1;

import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.List;
import java.util.ArrayList;
import java.io.IOException;


public class ProcessRing {

    private final int nodeCount;
    private final int runs;
    private final long delayMillis;

    private List<Process> nodes;
    private PrintWriter toFirst;
    private BufferedReader fromLast;

    public ProcessRing(int nodeCount, int runs, long delayMillis) {
        this.nodeCount = nodeCount;
        this.runs = runs;
        this.delayMillis = delayMillis;
    }

    public void start() throws IOException {

        List<ProcessBuilder> builders = new ArrayList<>();

        for (int i = 0; i < nodeCount; i++) {
            builders.add(createNodeBuilder(i));
        }

        nodes = ProcessBuilder.startPipeline(builders);

        toFirst = new PrintWriter(new OutputStreamWriter(nodes.get(0).getOutputStream()), true);
        fromLast = new BufferedReader(new InputStreamReader(nodes.get(nodeCount - 1).getInputStream()));

        log("%d Nodes gestartet, %d Durchläufe", nodeCount, runs);

    }

    public void injectToken(int startToken) {

        log("Speise Starttoken %d in Node 0 ein", startToken);
        toFirst.println(startToken);

    }

    public void closeRing() throws IOException {

        for (int run = 1; run <= runs; run++) {

            String token = fromLast.readLine();

            if (token == null) break;

            if (run < runs) {
                toFirst.println(token);
            } else {
                log("%d Durchläufe beendet. Endtoken = %s", runs, token);
            }
        }
        toFirst.close();

    }

    public void awaitTermination() throws InterruptedException {

        for (Process node : nodes) node.waitFor();
        log("Alle Nodes beendet.");

    }

    private ProcessBuilder createNodeBuilder(int id) {

        String javaBin = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = System.getProperty("java.class.path");

        ProcessBuilder pb = new ProcessBuilder(javaBin, "-cp", classpath, Node.class.getName(), String.valueOf(id), String.valueOf(runs), String.valueOf(delayMillis));

        pb.redirectError(ProcessBuilder.Redirect.INHERIT);

        return pb;
    }

    private void log(String format, Object... args) {
        String message = String.format(format, args);
        System.out.println("[Ring | PID " + ProcessHandle.current().pid() + "] " + message);
    }

    public static void main(String[] args) throws IOException, InterruptedException {

        // 4 Nodes, 10 Durchläufe, 1 s Pause pro Node
        ProcessRing ring = new ProcessRing(4, 10, 1000);

        // Nodes werden gestartet und per Pipe verkettet
        ring.start();
        // Starttoken wird in Node 0 eingespeist
        ring.injectToken(0);
        // Ausgabe von Node 3 zurück an Node 0
        ring.closeRing();
        // Warte bis alle Node-Prozesse beendet sind
        ring.awaitTermination();

        System.out.println("Fertig.");
    }
}