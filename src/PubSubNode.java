import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PubSubNode {
    public static void main(String[] args) throws Exception {
        int id = Integer.parseInt(args[0]);
        int max = Integer.parseInt(args[1]);
        String ownAddress = args[2];
        String previousAddress = args[3];
        int previousId = Integer.parseInt(args[4]);
        int token = 0;

        String ownTopic = id + " ";
        String previousTopic = previousId + " ";

        try (ZContext context = new ZContext()) {
            context.setLinger(-1);
            ZMQ.Socket pub = context.createSocket(SocketType.PUB);
            ZMQ.Socket sub = context.createSocket(SocketType.SUB);

            pub.bind(ownAddress);
            sub.subscribe(previousTopic);
            sub.connect(previousAddress);

            Thread.sleep(2000);

            for (int i = 0; i < max; i++) {
                if (id != 0 || i > 0) {
                    token = Integer.parseInt(sub.recvStr().substring(previousTopic.length()));
                }
                System.out.println("Node " + id + ": Token " + token);
                token++;
                pub.send(ownTopic + token);
            }

            if (id == 0) {
                sub.recvStr();
            }
        }
    }
}

