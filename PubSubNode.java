import java.io.BufferedReader;
import java.io.InputStreamReader;

import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PubSubNode {

    public static void main(String[] args) throws Exception {

        int id = Integer.parseInt(args[0]);
        int numberOfNodes = Integer.parseInt(args[1]);
        int rounds = Integer.parseInt(args[2]);

        int previousId = (id - 1 + numberOfNodes) % numberOfNodes;

        int ownPort = 5560 + id;
        int previousPort = 5560 + previousId;

        BufferedReader control = new BufferedReader(
                new InputStreamReader(System.in));

        try (ZContext context = new ZContext()) {

            ZMQ.Socket pub = context.createSocket(SocketType.PUB);
            ZMQ.Socket sub = context.createSocket(SocketType.SUB);

            pub.bind("tcp://127.0.0.1:" + ownPort);

            sub.connect("tcp://127.0.0.1:" + previousPort);

            sub.subscribe(previousId + " ");

            pub.setLinger(5000);
            sub.setReceiveTimeOut(100);

            boolean ready = false;

            while (!control.ready()) {

                pub.send(id + " READY");

                String message = sub.recvStr();

                if (message != null
                        && message.endsWith(" READY")
                        && !ready) {

                    System.out.println("READY");
                    System.out.flush();

                    ready = true;
                }
            }

            control.readLine();

            sub.setReceiveTimeOut(-1);

            if (id == numberOfNodes - 1) {
                pub.send(id + " 0");
            }

            for (int i = 0; i < rounds; i++) {

                int token = receiveToken(sub);

                System.err.println("Node " + id + ": " + token);

                token++;

                Thread.sleep(500);

                pub.send(id + " " + token);
            }

            if (id == 0) {
                System.err.println("Finaler Token: " + receiveToken(sub));
            }

            Thread.sleep(500);
        }
    }

    private static int receiveToken(ZMQ.Socket sub) {

        while (true) {

            String message = sub.recvStr();

            if (message == null) {
                continue;
            }

            String[] parts = message.split(" ", 2);

            if (!parts[1].equals("READY")) {
                return Integer.parseInt(parts[1]);
            }
        }
    }
}