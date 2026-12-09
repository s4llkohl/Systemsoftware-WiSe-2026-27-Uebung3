import org.zeromq.ZMQ;

public class PushPullNode {
    public static void main(String[] args) throws Exception {
        int id = Integer.parseInt(args[0]);
        int n = Integer.parseInt(args[1]);
        int maxRounds = Integer.parseInt(args[2]);

        ZMQ.Context ctx = ZMQ.context(1);

        ZMQ.Socket pull = ctx.socket(ZMQ.PULL);
        pull.bind("tcp://127.0.0.1:" + (5550 + id));

        ZMQ.Socket push = ctx.socket(ZMQ.PUSH);
        push.setLinger(1000);
        push.connect("tcp://127.0.0.1:" + (5550 + (id + 1) % n));

        for (int i = 0; i < maxRounds; i++) {
            int token = Integer.parseInt(pull.recvStr());
            System.out.println("Node " + id + " hat Token " + token);
            Thread.sleep(500);
            push.send(String.valueOf(token + 1));
        }

        push.close();
        pull.close();
        ctx.term();
    }
}
