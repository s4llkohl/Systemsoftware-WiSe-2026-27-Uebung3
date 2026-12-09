import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

import java.nio.charset.StandardCharsets;

public class PubSubNode {
    private static final long READY_INTERVAL_MILLIS = 50;

    public static void main(String[] args) throws Exception {
        if (args.length != 8 || !args[0].equals("--ring")) {
            System.err.println(
                    "Usage: java PubSubNode --ring <id> <pub-endpoint> <predecessor-endpoint> "
                            + "<predecessor-id> <parent-endpoint> <rounds> <sleep-ms>");
            System.exit(1);
        }

        String id = args[1];
        String pubEndpoint = args[2];
        String predecessorEndpoint = args[3];
        String predecessorId = args[4];
        String parentEndpoint = args[5];
        int rounds = Integer.parseInt(args[6]);
        long sleepMillis = Long.parseLong(args[7]);
        boolean firstNode = !parentEndpoint.isEmpty();
        if (rounds < 1 || sleepMillis < 0) {
            throw new IllegalArgumentException("Rounds must be positive and sleep-ms non-negative.");
        }

        try (ZContext context = new ZContext()) {
            ZMQ.Socket publisher = context.createSocket(SocketType.PUB);
            ZMQ.Socket subscriber = context.createSocket(SocketType.SUB);
            publisher.setLinger(1000);
            subscriber.setLinger(0);
            subscriber.setReceiveTimeOut((int) READY_INTERVAL_MILLIS);

            publisher.bind(pubEndpoint);
            subscriber.subscribe(predecessorId.getBytes(StandardCharsets.UTF_8));
            subscriber.connect(predecessorEndpoint);
            if (firstNode) {
                subscriber.connect(parentEndpoint);
            }

            awaitRingReady(id, predecessorId, firstNode, publisher, subscriber);
            System.out.println("READY " + id);
            System.out.flush();

            for (int iteration = 1; iteration <= rounds; iteration++) {
                long token = waitForToken(subscriber, publisher, id);
                System.err.println("Node " + id + " received token " + token
                        + " (iteration " + iteration + "/" + rounds + ")");
                publish(publisher, id, "TOKEN " + Math.addExact(token, 1));
                if (sleepMillis > 0) {
                    Thread.sleep(sleepMillis);
                }
            }

            if (firstNode) {
                long finalToken = waitForToken(subscriber, null, id);
                System.out.println("FINAL " + finalToken);
                System.out.flush();
            }
        }
    }

    private static void awaitRingReady(
            String id,
            String predecessorId,
            boolean firstNode,
            ZMQ.Socket publisher,
            ZMQ.Socket subscriber
    ) throws InterruptedException {
        boolean predecessorReady = false;
        boolean parentReady = !firstNode;
        long nextReadyMessage = 0;

        while (!predecessorReady || !parentReady) {
            long now = System.currentTimeMillis();
            if (now >= nextReadyMessage) {
                publish(publisher, id, "READY");
                nextReadyMessage = now + READY_INTERVAL_MILLIS;
            }

            ReceivedMessage message = receive(subscriber);
            if (message == null) {
                continue;
            }
            if (!message.topic.equals(predecessorId)) {
                continue;
            }
            if (message.payload.equals("READY")) {
                predecessorReady = true;
            } else if (firstNode && message.payload.equals("BOOT")) {
                parentReady = true;
            }
        }
    }

    private static long waitForToken(ZMQ.Socket subscriber, ZMQ.Socket publisher, String id) {
        long nextReadyMessage = 0;
        while (true) {
            long now = System.currentTimeMillis();
            if (publisher != null && now >= nextReadyMessage) {
                publish(publisher, id, "READY");
                nextReadyMessage = now + READY_INTERVAL_MILLIS;
            }

            ReceivedMessage message = receive(subscriber);
            if (message == null || !message.payload.startsWith("TOKEN ")) {
                continue;
            }
            return Long.parseLong(message.payload.substring("TOKEN ".length()));
        }
    }

    private static ReceivedMessage receive(ZMQ.Socket subscriber) {
        String topic = subscriber.recvStr();
        if (topic == null) {
            return null;
        }
        String payload = subscriber.recvStr();
        if (payload == null) {
            throw new IllegalStateException("Received a ZeroMQ message without a payload.");
        }
        return new ReceivedMessage(topic, payload);
    }

    private static void publish(ZMQ.Socket publisher, String topic, String payload) {
        if (!publisher.sendMore(topic) || !publisher.send(payload)) {
            throw new IllegalStateException("Could not publish a message on topic " + topic + ".");
        }
    }

    private static final class ReceivedMessage {
        private final String topic;
        private final String payload;

        private ReceivedMessage(String topic, String payload) {
            this.topic = topic;
            this.payload = payload;
        }
    }
}
