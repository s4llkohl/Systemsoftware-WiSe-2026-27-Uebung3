import org.zeromq.ZContext;
import org.zeromq.ZMQ;
import org.zeromq.SocketType;

public class PubSubNode {

    public static void main(String[] args) throws Exception {

        int id = Integer.parseInt(args[0]);
        int previousId = Integer.parseInt(args[1]);
        int maxRounds = Integer.parseInt(args[2]);

        try (ZContext context = new ZContext()) {

            context.setLinger(1000);

            ZMQ.Socket pub = context.createSocket(SocketType.PUB);
            ZMQ.Socket sub = context.createSocket(SocketType.SUB);

            pub.bind("tcp://127.0.0.1:" + (6000 + id));

            sub.subscribe(previousId + " ");
            sub.connect("tcp://127.0.0.1:" + (6000 + previousId));

            // Initialen Token einspeisen
            if (id == 1) {
                Thread.sleep(2000);
                pub.send(id + " 0");
            }

            for (int i = 0; i < maxRounds; i++) {

                String message = sub.recvStr();
                int token = Integer.parseInt(message.split(" ")[1]);

                System.out.println("Node " + id + ": Token " + token);

                token++;

                Thread.sleep(250);

                pub.send(id + " " + token);
            }

            // Letzten Token empfangen
            if (id == 2) {
                sub.recvStr();
            }
        }
    }
}
