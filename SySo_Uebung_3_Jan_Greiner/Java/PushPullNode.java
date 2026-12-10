import org.zeromq.SocketType;
import org.zeromq.ZMQ;

public class PushPullNode {

    public static void main(String[] args) throws InterruptedException {
        if (args.length != 5) {
            System.err.println("Aufruf: java PushPullNode <ID> <PULL-Endpoint> <PUSH-Endpoint> <max. Durchläufe> <Pause in ms>");
            System.exit(1);
        }

        int id = Integer.parseInt(args[0]);
        String pullEndpoint = args[1];
        String pushEndpoint = args[2];
        int maxRuns = Integer.parseInt(args[3]);
        long pause = Long.parseLong(args[4]);

        ZMQ.Context context = ZMQ.context(1);

        ZMQ.Socket pull = context.socket(SocketType.PULL);
        pull.bind(pullEndpoint);

        ZMQ.Socket push = context.socket(SocketType.PUSH);
        push.setLinger(500);
        push.connect(pushEndpoint);

        for (int run = 0; run < maxRuns; run++) {
            String message = pull.recvStr();
            int token = Integer.parseInt(message.trim());

            System.out.println("Node " + id + ": Token = " + token);

            token++;

            Thread.sleep(pause);

            push.send(String.valueOf(token));
        }

        pull.close();
        push.close();
        context.term();
    }
}