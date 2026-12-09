import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullNode {
    public static void main(String[] args) throws Exception {
        if (args.length != 7 || !args[0].equals("--ring")) {
            System.err.println(
                    "Usage: java PushPullNode --ring <id> <pull-endpoint> <next-endpoint> <rounds> <sleep-ms> <first-node>");
            System.exit(1);
        }

        String id = args[1];
        String pullEndpoint = args[2];
        String nextEndpoint = args[3];
        int rounds = Integer.parseInt(args[4]);
        long sleepMillis = Long.parseLong(args[5]);
        boolean firstNode = Boolean.parseBoolean(args[6]);
        if (rounds < 1 || sleepMillis < 0) {
            throw new IllegalArgumentException("Rounds must be positive and sleep-ms non-negative.");
        }

        try (ZContext context = new ZContext()) {
            ZMQ.Socket pull = context.createSocket(SocketType.PULL);
            ZMQ.Socket push = context.createSocket(SocketType.PUSH);
            pull.setLinger(0);
            push.setLinger(0);
            pull.bind(pullEndpoint);
            push.connect(nextEndpoint);

            System.out.println("READY " + id);
            System.out.flush();

            for (int iteration = 1; iteration <= rounds; iteration++) {
                long token = receiveToken(pull);
                System.err.println("Node " + id + " received token " + token
                        + " (iteration " + iteration + "/" + rounds + ")");
                push.send(Long.toString(Math.addExact(token, 1)));
                if (sleepMillis > 0) {
                    Thread.sleep(sleepMillis);
                }
            }

            if (firstNode) {
                long finalToken = receiveToken(pull);
                System.out.println("FINAL " + finalToken);
                System.out.flush();
            }

            push.close();
            pull.close();
        }
    }

    private static long receiveToken(ZMQ.Socket pull) {
        String message = pull.recvStr();
        if (message == null) {
            throw new IllegalStateException("The PULL socket was closed before receiving a token.");
        }
        return Long.parseLong(message);
    }
}
