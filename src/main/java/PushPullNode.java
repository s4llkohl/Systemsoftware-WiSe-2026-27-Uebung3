import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

// Wird von PushPullRing gestartet.
public class PushPullNode {

    public static void main(String[] args) throws InterruptedException {
        int id = Integer.parseInt(args[0]);
        int rounds = Integer.parseInt(args[1]);
        String ownAddress = args[2];
        String nextAddress = args[3];

        try (ZContext context = new ZContext()) {
            // Beim Beenden bis zu 1 s warten, damit der letzte Token noch gesendet wird.
            context.setLinger(1000);

            ZMQ.Socket pull = context.createSocket(SocketType.PULL);
            pull.bind(ownAddress);
            ZMQ.Socket push = context.createSocket(SocketType.PUSH);
            push.connect(nextAddress);

            for (int i = 0; i < rounds; i++) {
                int token = Integer.parseInt(pull.recvStr()); // wartet, bis ein Token ankommt
                System.out.println("PushPullNode " + id + ": Token " + token);
                Thread.sleep(500);

                token++;
                push.send("" + token);
            }
        }
    }
}
