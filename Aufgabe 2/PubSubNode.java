import org.zeromq.ZMQ;

public class PubSubNode {
    public static void main(String[] args) throws Exception {
        int id = Integer.parseInt(args[0]);
        int n = Integer.parseInt(args[1]);
        int maxRounds = Integer.parseInt(args[2]);
        int pred = (id - 1 + n) % n;

        ZMQ.Context ctx = ZMQ.context(1);

        ZMQ.Socket pub = ctx.socket(ZMQ.PUB);
        pub.setLinger(1000);
        pub.bind("tcp://127.0.0.1:" + (5550 + id));

        ZMQ.Socket sub = ctx.socket(ZMQ.SUB);
        sub.connect("tcp://127.0.0.1:" + (5550 + pred));
        sub.subscribe((pred + " ").getBytes());

        if (id == 0) {
            Thread.sleep(3000);
            pub.send(id + " 0");
        }

        for (int i = 0; i < maxRounds; i++) {
            String msg = sub.recvStr();
            int token = Integer.parseInt(msg.split(" ")[1]);
            System.out.println("Node " + id + " hat Token " + token);
            Thread.sleep(500);
            pub.send(id + " " + (token + 1));
        }

        pub.close();
        sub.close();
        ctx.term();
    }
}
