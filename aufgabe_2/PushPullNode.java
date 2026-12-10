import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullNode {
    public static void main(String[] args) throws Exception {
        int id = Integer.parseInt(args[0]);
        int ownPort = Integer.parseInt(args[1]);
        int nextPort = Integer.parseInt(args[2]);
        int maxDurchlaeufe = Integer.parseInt(args[3]);

        try (ZContext context = new ZContext()) {
            ZMQ.Socket pull = context.createSocket(SocketType.PULL);
            pull.bind("tcp://*:" + ownPort);

            ZMQ.Socket push = context.createSocket(SocketType.PUSH);
            push.connect("tcp://localhost:" + nextPort);

            for (int i = 0; i < maxDurchlaeufe; i++) {
                String msg = pull.recvStr();
                int token = Integer.parseInt(msg.trim());

                System.out.println("PushPullNode " + id + " | Durchlauf " + (i + 1) + " | Token: " + token);

                Thread.sleep(1000);

                token++;
                push.send(String.valueOf(token));
            }

            System.out.println("PushPullNode " + id + " beendet sich.");
        }
    }
}