import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PubSubNode {
    public static void main(String[] args) throws Exception {
        int id = Integer.parseInt(args[0]);
        int ownPort = Integer.parseInt(args[1]);
        int prevId = Integer.parseInt(args[2]);
        int prevPort = Integer.parseInt(args[3]);
        int maxDurchlaeufe = Integer.parseInt(args[4]);
        int starterPort = Integer.parseInt(args[5]);

        try (ZContext context = new ZContext()) {
            ZMQ.Socket pub = context.createSocket(SocketType.PUB);
            pub.bind("tcp://*:" + ownPort);

            ZMQ.Socket sub = context.createSocket(SocketType.SUB);
            sub.connect("tcp://localhost:" + prevPort);
            if (id == 1) {
                sub.connect("tcp://localhost:" + starterPort);
            }
            sub.subscribe((prevId + " ").getBytes(ZMQ.CHARSET));

            for (int i = 0; i < maxDurchlaeufe; i++) {
                String msg = sub.recvStr();
                String[] parts = msg.trim().split(" ");
                int token = Integer.parseInt(parts[1]);

                System.out.println("PubSubNode " + id + " | Durchlauf " + (i + 1) + " | Token: " + token);

                Thread.sleep(1000);

                token++;
                pub.send(id + " " + token);
            }

            System.out.println("PubSubNode " + id + " beendet sich.");
        }
    }
}