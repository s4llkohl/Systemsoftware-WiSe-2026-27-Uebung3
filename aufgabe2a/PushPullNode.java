package aufgabe2a;

import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullNode implements AutoCloseable {

    private final int id;
    private final int nodeCount;
    private final int maxRuns;
    private final long delayMillis;

    private final ZContext context;
    private final ZMQ.Socket pull;
    private final ZMQ.Socket push;

    public PushPullNode(int id, int nodeCount, int maxRuns, long delayMillis, int basePort) {

        this.id = id;
        this.nodeCount = nodeCount;
        this.maxRuns = maxRuns;
        this.delayMillis = delayMillis;

        context = new ZContext();
        // ausstehende Nachrichten werden beim Schliessen noch zugestellt
        context.setLinger(1000);

        pull = context.createSocket(SocketType.PULL);
        pull.bind("tcp://*:" + (basePort + id));

        int successor = (id + 1) % nodeCount;
        push = context.createSocket(SocketType.PUSH);
        push.connect("tcp://localhost:" + (basePort + successor));

        log("PULL :%d, PUSH -> :%d", basePort + id, basePort + successor);
    }


    public void run() throws InterruptedException {

        for (int run = 1; run <= maxRuns; run++) {

            int token = receiveToken();

            log("Durchlauf %d von %d, Token: %d", run, maxRuns, token);
            pause();
            token++;

            if (isLastHop(run)) {
                log("Ring beendet. Endtoken = %d", token);
                break;
            }
            sendToken(token);
        }

        log("Alle Durchlaeufe sind erledigt. Bitte beende das Programm.");

    }

    private boolean isLastHop(int round) {
        return id == nodeCount - 1 && round == maxRuns;
    }

    private int receiveToken() {
        return Integer.parseInt(pull.recvStr().trim());
    }

    private void sendToken(int token) {
        push.send(String.valueOf(token));
    }

    private void pause() throws InterruptedException {
        if (delayMillis > 0) Thread.sleep(delayMillis);
    }

    private void log(String format, Object... args) {
        String message = String.format(format, args);
        System.out.println("[PushPullNode " + id + " | PID " + ProcessHandle.current().pid() + "] " + message);
    }

    @Override
    public void close() {
        context.close();
    }

    public static void main(String[] args) throws InterruptedException {
        try (PushPullNode node = new PushPullNode(Integer.parseInt(args[0]), Integer.parseInt(args[1]), Integer.parseInt(args[2]), Long.parseLong(args[3]), Integer.parseInt(args[4]))) {
            node.run();
        }
    }
}

