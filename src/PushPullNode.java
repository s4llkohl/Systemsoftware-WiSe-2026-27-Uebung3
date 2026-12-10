import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullNode {
    public static void main(String[] args) {
        int id = Integer.parseInt(args[0]);
        int max = Integer.parseInt(args[1]);
        String ownAddress = args[2];
        String nextAddress = args[3];

        try (ZContext c = new ZContext()) {
            c.setLinger(-1);
            ZMQ.Socket pull = c.createSocket(SocketType.PULL);
            ZMQ.Socket push = c.createSocket(SocketType.PUSH);

            pull.bind(ownAddress);
            push.connect(nextAddress);

            for (int i = 0; i < max; i++) {
                int token = Integer.parseInt(pull.recvStr());
                System.out.println("Node " + id + ": Token " + token);
                token++;
                push.send(String.valueOf(token));
            }
        }
    }
}
