package aufgabe2a;

import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;
import java.util.ArrayList;

public class PushPullRing implements AutoCloseable {

    private final int nodeCount;
    private final int runs;
    private final long delayMs;
    private final int basePort;

    private final List<Process> nodes = new ArrayList<>();
    private final ZContext context = new ZContext();

    public PushPullRing(int nodeCount, int runs, long delayMs, int basePort) {
        this.nodeCount = nodeCount;
        this.runs = runs;
        this.delayMs = delayMs;
        this.basePort = basePort;
        context.setLinger(5000);
    }

    // Startet alle Node-Prozesse
    public void start() throws IOException {

        for (int i = 0; i < nodeCount; i++) {
            nodes.add(createNodeBuilder(i).start());
        }

        log("%d Nodes gestartet.", nodeCount);
    }

    // Sendet Start-Token an PULL-Socket
    public void injectToken(int startToken) {

        ZMQ.Socket inject = context.createSocket(SocketType.PUSH);

        inject.connect("tcp://localhost:" + basePort);
        // wird gepuffert, bis Node 0 erreichbar ist
        inject.send(String.valueOf(startToken));

        log("Starttoken %d an Node 0 gesendet.", startToken);
    }

    public void awaitTermination() throws InterruptedException {
        for (Process node : nodes) node.waitFor();
        log("Alle Nodes beendet.");
    }

    private ProcessBuilder createNodeBuilder(int id) {

        String javaBin = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = System.getProperty("java.class.path");

        ProcessBuilder pb = new ProcessBuilder(javaBin, "-cp", classpath, PushPullNode.class.getName(), String.valueOf(id), String.valueOf(nodeCount), String.valueOf(runs), String.valueOf(delayMs), String.valueOf(basePort));
        pb.inheritIO();

        return pb;
    }

    private void log(String format, Object... args) {
        String message = String.format(format, args);
        System.out.println("[PushPullRing | PID " + ProcessHandle.current().pid() + "] " + message);
    }

    @Override
    public void close() {
        context.close();
    }

    public static void main(String[] args) throws IOException, InterruptedException {

        // 4 Nodes, 10 Durchlaeufe, 1 s Pause, Ports ab 5550
        try (PushPullRing ring = new PushPullRing(4, 10, 1000, 5550)) {

            // Nodes werden gestartet und verbinden sich selbst zum Ring
            ring.start();
            // Starttoken per PUSH an Node 0
            ring.injectToken(0);
            // Wartet, bis sich alle Node-Prozesse beendet haben
            ring.awaitTermination();
        }

        System.out.println("Fertig.");
    }
}
