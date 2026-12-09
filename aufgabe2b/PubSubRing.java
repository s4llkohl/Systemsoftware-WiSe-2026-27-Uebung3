package aufgabe2b;

import aufgabe2a.PushPullNode;
import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;
import java.util.ArrayList;

public class PubSubRing implements AutoCloseable {

    private static final long SUBSCRIPTION_WAIT_MS = 3000;

    private final int nodeCount;
    private final int runs;
    private final long delayMillis;
    private final int basePort;

    private final List<Process> nodes = new ArrayList<>();
    private final ZContext context = new ZContext();
    private final ZMQ.Socket inject;

    public PubSubRing(int nodeCount, int runs, long delayMillis, int basePort) {

        this.nodeCount = nodeCount;
        this.runs = runs;
        this.delayMillis = delayMillis;
        this.basePort = basePort;

        context.setLinger(1000);
        inject = context.createSocket(SocketType.PUB);
        // Vor dem Start der Nodes -> binden
        inject.bind("tcp://*:" + (basePort + nodeCount));
    }

    // Startet alle Node-Prozesse
    public void start() throws IOException {

        for (int i = 0; i < nodeCount; i++) {
            nodes.add(createNodeBuilder(i).start());
        }

        log("%d Nodes gestartet.", nodeCount);
    }

    // Wartet auf die Abos und veröffentlicht den Starttoken unter dem Topic von der Node n-1
    public void injectToken(int startToken) throws InterruptedException {

        log("Warte %d ms, bis alle SUB-Sockets verbunden sind ...", SUBSCRIPTION_WAIT_MS);
        Thread.sleep(SUBSCRIPTION_WAIT_MS);

        String topic = PubSubNode.topicOf(nodeCount - 1);
        inject.sendMore(topic);
        inject.send(String.valueOf(startToken));
        log("Starttoken %d unter Topic '%s' veröffentlicht.", startToken, topic);
    }

    public void awaitTermination() throws InterruptedException {
        for (Process node : nodes) node.waitFor();
        log("Alle Nodes beendet.");
    }

    private ProcessBuilder createNodeBuilder(int id) {
        String javaBin = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = System.getProperty("java.class.path");
        ProcessBuilder pb = new ProcessBuilder(javaBin, "-cp", classpath, PubSubNode.class.getName(),
                String.valueOf(id), String.valueOf(nodeCount), String.valueOf(runs),
                String.valueOf(delayMillis), String.valueOf(basePort));
        pb.inheritIO();
        return pb;
    }

    private void log(String format, Object... args) {
        String message = String.format(format, args);
        System.out.println("[PubSubRing | PID " + ProcessHandle.current().pid() + "] " + message);
    }

    @Override
    public void close() {
        context.close();
    }

    public static void main(String[] args) throws IOException, InterruptedException {

        // 4 Nodes, 10 Durchläufe, 1 s Pause, Ports ab 5600
        try (PubSubRing ring = new PubSubRing(4, 10, 1000, 5600)) {

            // Nodes wird gestartet und jede abonniert ihren Vorgänger
            ring.start();
            // wartet auf die Abos, dann wird der Starttoken veröffentlicht
            ring.injectToken(0);
            // wartet, bis alle Node-Prozesse beendet sind
            ring.awaitTermination();
        }

        System.out.println("Fertig.");
    }
}

