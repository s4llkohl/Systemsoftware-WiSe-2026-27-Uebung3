import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullNode {

    public static void main(String[] args) throws Exception {

        int id = Integer.parseInt(args[0]);
        int numberOfNodes = Integer.parseInt(args[1]);
        int rounds = Integer.parseInt(args[2]);

        int ownPort = 5550 + id;
        int nextPort = 5550 + (id + 1) % numberOfNodes;

        try (ZContext context = new ZContext()) {

            ZMQ.Socket pull = context.createSocket(SocketType.PULL);
            ZMQ.Socket push = context.createSocket(SocketType.PUSH);

            pull.bind("tcp://127.0.0.1:" + ownPort);
            push.connect("tcp://127.0.0.1:" + nextPort);

            push.setLinger(5000);

            for (int i = 0; i < rounds; i++) {

                int token = Integer.parseInt(pull.recvStr());

                System.out.println("Node " + id + ": " + token);

                token++;

                Thread.sleep(500);

                push.send(String.valueOf(token));
            }

            if (id == 0) {
                System.out.println("Finaler Token: " + pull.recvStr());
            }
        }
    }
}