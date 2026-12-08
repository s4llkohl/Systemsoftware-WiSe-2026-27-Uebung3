
import org.zeromq.ZMQ;

import java.util.UUID;

public class PushPullNode {

    public static void main(String[] args)
            throws InterruptedException {

        String id = UUID.randomUUID().toString();

        String ownAddress = args[0];
        String nextAddress = args[1];

        int maxToken = Integer.parseInt(args[2]);
        int numberOfNodes = Integer.parseInt(args[3]);
        int sleepMillis = Integer.parseInt(args[4]);

        ZMQ.Context context = ZMQ.context(1);

        ZMQ.Socket pull = context.socket(ZMQ.PULL);
        ZMQ.Socket push = context.socket(ZMQ.PUSH);

        pull.setLinger(1000);
        push.setLinger(1000);


        pull.bind(ownAddress);

        push.connect(nextAddress);

        System.out.println("READY");
        System.out.flush();

        while (true) {

            String message = pull.recvStr();

            if (message.startsWith("STOP:")) {

                int remaining = Integer.parseInt(
                        message.substring(5)
                );

                if (remaining > 1) {
                    push.send("STOP:" + (remaining - 1));
                }

                break;
            }

            int token = Integer.parseInt(message);

            System.err.println(
                    "Node " + id + " empfaengt Token: " + token
            );

            token++;

            if (token >= maxToken) {

                System.err.println("Maximale Anzahl erreicht.");

                if (numberOfNodes > 1) {
                    push.send("STOP:" + (numberOfNodes - 1));
                }

                break;
            }

            push.send(String.valueOf(token));

            if (sleepMillis > 0) {
                Thread.sleep(sleepMillis);
            }
        }

        // Sockets und Kontext schließen
        pull.close();
        push.close();
        context.term();
    }
}
