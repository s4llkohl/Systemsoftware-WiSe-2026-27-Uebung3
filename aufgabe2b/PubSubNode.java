package aufgabe2b;

import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PubSubNode implements AutoCloseable {

    private final int id;
    private final int nodeCount;
    private final int maxRuns;
    private final long delayMillis;
    private final String ownTopic;

    private final ZContext context;
    private final ZMQ.Socket pub;
    private final ZMQ.Socket sub;

    public PubSubNode(int id, int nodeCount, int maxRuns, long delayMillis, int basePort) {
        this.id = id;
        this.nodeCount = nodeCount;
        this.maxRuns = maxRuns;
        this.delayMillis = delayMillis;
        this.ownTopic = topicOf(id);

        int predecessor = (id - 1 + nodeCount) % nodeCount;

        context = new ZContext();
        context.setLinger(1000);

        pub = context.createSocket(SocketType.PUB);
        pub.bind("tcp://*:" + (basePort + id));

        sub = context.createSocket(SocketType.SUB);
        sub.connect("tcp://localhost:" + (basePort + predecessor));
        if (id == 0) {
            // Einspeisung durch Ring
            sub.connect("tcp://localhost:" + (basePort + nodeCount));
        }
        sub.subscribe(topicOf(predecessor).getBytes(ZMQ.CHARSET));

        log("Publisher :%d (Topic '%s'), Subscriber -> :%d (Topic '%s')",
                basePort + id, ownTopic, basePort + predecessor, topicOf(predecessor));
    }

    // Topic einer Node -> ID mit Trennzeichen
    public static String topicOf(int nodeId) {
        return nodeId + ":";
    }

    // Führt Durchläufe aus und beendet sich danach
    public void run() throws InterruptedException {
        for (int round = 1; round <= maxRuns; round++) {
            int token = receiveToken();
            log("Durchlauf %d von %d: Token: %d", round, maxRuns, token);
            pause();
            token++;

            if (isLastHop(round)) {
                log("Ring beendet. Endtoken = %d", token);
                break;
            }
            publishToken(token);
        }
        log("Alle Durchlaeufe sind erledigt. Bitte beende das Programm.");
    }

    private boolean isLastHop(int round) {
        return id == nodeCount - 1 && round == maxRuns;
    }

    // Empfängt [Topic][Token] und gibt den Token zurück
    private int receiveToken() {
        // Topic-Frame, durch Sub gefiltert
        sub.recvStr();
        return Integer.parseInt(sub.recvStr().trim());
    }

    // Published den Token unter der eigenen ID
    private void publishToken(int token) {
        pub.sendMore(ownTopic);
        pub.send(String.valueOf(token));
    }

    private void pause() throws InterruptedException {
        if (delayMillis > 0) Thread.sleep(delayMillis);
    }

    private void log(String format, Object... args) {
        String message = String.format(format, args);
        System.out.println("[PubSubNode " + id + " | PID " + ProcessHandle.current().pid() + "] " + message);
    }

    @Override
    public void close() {
        context.close();
    }

    public static void main(String[] args) throws InterruptedException {

        try (PubSubNode node = new PubSubNode(Integer.parseInt(args[0]), Integer.parseInt(args[1]), Integer.parseInt(args[2]), Long.parseLong(args[3]), Integer.parseInt(args[4]))) {
            node.run();
        }
    }
}

