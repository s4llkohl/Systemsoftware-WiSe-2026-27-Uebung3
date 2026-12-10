import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullRing {
    public static void main() throws Exception {
        int nodeCount = 4;
        int max = 10;
        int token = 0;
        int basePort = 1000;
        String classpath = System.getProperty("java.class.path");

        try (ZContext context = new ZContext()) {
            ZMQ.Socket pull = context.createSocket(SocketType.PULL);
            ZMQ.Socket push = context.createSocket(SocketType.PUSH);

            pull.bind("tcp://127.0.0.1:" + (basePort + nodeCount));
            push.connect("tcp://127.0.0.1:" + basePort);

            for (int i = 0; i < nodeCount; i++) {
                String ownAddress = "tcp://127.0.0.1:" + (basePort + i);
                String nextAddress = "tcp://127.0.0.1:" + (basePort + i + 1);

                ProcessBuilder pb = new ProcessBuilder(
                        "java", "-cp", classpath, "PushPullNode",
                        String.valueOf(i), String.valueOf(max), ownAddress, nextAddress
                );
                pb.inheritIO();
                pb.start();
            }

            for (int i = 0; i < max; i++) {
                push.send(String.valueOf(token));
                token = Integer.parseInt(pull.recvStr());
                // Thread.sleep(1000);
            }
        }
    }
}



