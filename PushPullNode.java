import org.zeromq.ZContext;
import org.zeromq.ZMQ;
import org.zeromq.SocketType;

public class PushPullNode {

    public static void main(String[] args) throws Exception {

        int id = Integer.parseInt(args[0]);
        int nextId = Integer.parseInt(args[1]);
        int maxRounds = Integer.parseInt(args[2]);

        try (ZContext context = new ZContext()) {

            context.setLinger(-1);

            ZMQ.Socket pull = context.createSocket(SocketType.PULL);
            ZMQ.Socket push = context.createSocket(SocketType.PUSH);

            pull.bind("tcp://127.0.0.1:" + (5000 + id));
            push.connect("tcp://127.0.0.1:" + (5000 + nextId));

            for (int i = 0; i < maxRounds; i++) {

                int token = Integer.parseInt(pull.recvStr());

                System.out.println("Node " + id + ": Token " + token);

                token++;

                Thread.sleep(250);

                push.send(String.valueOf(token));
            }

            // Letzten zurückkehrenden Token empfangen
            if (id == 1) {
                pull.recvStr();
            }
        }
    }
}
