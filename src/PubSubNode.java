
import org.zeromq.ZMQ;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class PubSubNode {

    public static void main(String[] args)
            throws InterruptedException {

        String id = args[0];
        String predecessorId = args[1];

        String ownAddress = args[2];
        String predecessorAddress = args[3];

        int maxToken = Integer.parseInt(args[4]);
        int numberOfNodes = Integer.parseInt(args[5]);
        int initialToken = Integer.parseInt(args[6]);

        boolean firstNode = Boolean.parseBoolean(args[7]);

        ZMQ.Context context = ZMQ.context(1);


        ZMQ.Socket pub = context.socket(ZMQ.PUB);
        ZMQ.Socket sub = context.socket(ZMQ.SUB);

        pub.setLinger(2000);
        sub.setLinger(2000);

        pub.bind(ownAddress);

        sub.subscribe(
                predecessorId.getBytes(StandardCharsets.UTF_8)
        );

        sub.connect(predecessorAddress);

        System.out.println("READY");
        System.out.flush();

        if (firstNode) {
            Thread.sleep(3000);
        }

        boolean useInitialToken = firstNode;
        int token = initialToken;

        while (true) {

            String message;

            if (useInitialToken) {

                message = "TOKEN:" + token;
                useInitialToken = false;

            } else {

                String receivedTopic = sub.recvStr();
                message = sub.recvStr();
            }

            if (message.startsWith("STOP:")) {

                int remaining = Integer.parseInt(
                        message.substring(5)
                );

                System.err.println(
                        "Node " + id + " erhaelt STOP-Signal."
                );

                if (remaining > 1) {
                    pub.sendMore(id);
                    pub.send("STOP:" + (remaining - 1));
                }

                Thread.sleep(200);
                break;
            }

            token = Integer.parseInt(
                    message.substring("TOKEN:".length())
            );

            System.err.println(
                    "Node " + id + " empfaengt Token: " + token
            );

            token++;

            if (token >= maxToken) {

                System.err.println(
                        "Node " + id + ": Maximum erreicht."
                );

                if (numberOfNodes > 1) {
                    pub.sendMore(id);
                    pub.send("STOP:" + (numberOfNodes - 1));
                }

                Thread.sleep(200);
                break;
            }

            pub.sendMore(id);
            pub.send("TOKEN:" + token);
        }

        sub.close();
        pub.close();
        context.term();
    }
}
