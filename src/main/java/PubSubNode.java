import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

// Wird von PubSubRing gestartet.
public class PubSubNode {

    public static void main(String[] args) throws InterruptedException {
        int id = Integer.parseInt(args[0]);
        int previous = Integer.parseInt(args[1]);
        int rounds = Integer.parseInt(args[2]);
        String address = args[3];

        try (ZContext context = new ZContext()) {
            // Beim Beenden bis zu 1 s warten, damit der letzte Token noch gesendet wird.
            context.setLinger(1000);

            ZMQ.Socket pub = context.createSocket(SocketType.PUB);
            pub.bind(address + id);

            ZMQ.Socket sub = context.createSocket(SocketType.SUB);
            sub.subscribe(previous + " ");
            sub.connect(address + previous);
            if (id == 1) {
                sub.connect(address + 0);
            }

            for (int i = 0; i < rounds; i++) {
                String message = sub.recvStr(); // Aufbau: "<ID> <Token>"
                int token = Integer.parseInt(message.split(" ")[1]);
                System.out.println("PubSubNode " + id + ": Token " + token);
                Thread.sleep(500);

                token++;
                pub.send(id + " " + token);
            }
        }
    }
}
