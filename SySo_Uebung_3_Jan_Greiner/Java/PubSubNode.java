import org.zeromq.SocketType;
import org.zeromq.ZMQ;

public class PubSubNode {


    private static final long STARTUP_WAIT_MS = 2000;

    public static void main(String[] args) throws InterruptedException {
        if (args.length != 6 && args.length != 7) {
            System.err.println("Aufruf: java PubSubNode <ID> <Vorgänger-ID> <PUB-Endpoint> <SUB-Endpoint> "
                    + "<max. Durchläufe> <Pause in ms> [Start-Token]");
            System.exit(1);
        }

        String id = args[0];
        String predecessorId = args[1];
        String pubEndpoint = args[2];
        String subEndpoint = args[3];
        int numberOfRuns = Integer.parseInt(args[4]);
        long pause = Long.parseLong(args[5]);
        Integer startToken = args.length == 7 ? Integer.valueOf(args[6]) : null;

        ZMQ.Context context = ZMQ.context(1);

        ZMQ.Socket pub = context.socket(SocketType.PUB);
        pub.setLinger(500);
        pub.bind(pubEndpoint);

        ZMQ.Socket sub = context.socket(SocketType.SUB);
        sub.connect(subEndpoint);                        //--> Verbindung zum PUB-Socket des Vorgängers
        sub.subscribe(predecessorId.getBytes(ZMQ.CHARSET)); //--> nur die ID des direkten Vorgängers als Topic

        if (startToken != null) {
            Thread.sleep(STARTUP_WAIT_MS);               //--> warten, bis alle Abonnements stehen
        }

        for (int run = 0; run < numberOfRuns; run++) {
            int token;
            if (run == 0 && startToken != null) {
                token = startToken;
            } else {
                token = receive(sub, predecessorId);     //--> 1. Token empfangen (blockiert)
            }

            System.out.println("Node " + id + ": Token = " + token);

            token++;

            Thread.sleep(pause);

            pub.sendMore(id);
            pub.send(String.valueOf(token));
        }

        pub.close();
        sub.close();
        context.term();
    }

    /*---------- Wartet auf eine Nachricht mit exakt dem Topic des Vorgängers und liefert den Token. ----------*/
    private static int receive(ZMQ.Socket sub, String predecessorId) {
        while (true) {
            String topic = sub.recvStr();                //--> 1. Frame: Topic
            String payload = sub.recvStr();              //--> 2. Frame: Token
            if (topic.equals(predecessorId)) {
                return Integer.parseInt(payload.trim());
            }
        }
    }
}