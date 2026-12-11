import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullRing {

    public static void main(String[] args) throws Exception {

        int numberOfNodes = 4;
        int rounds = 10;

        Process[] nodes = new Process[numberOfNodes];

        for (int i = 0; i < numberOfNodes; i++) {

            ProcessBuilder builder = new ProcessBuilder(
                    "java",
                    "-cp",
                    System.getProperty("java.class.path"),
                    "PushPullNode",
                    String.valueOf(i),
                    String.valueOf(numberOfNodes),
                    String.valueOf(rounds)
            );

            builder.inheritIO();

            nodes[i] = builder.start();
        }

        try (ZContext context = new ZContext()) {

            ZMQ.Socket push = context.createSocket(SocketType.PUSH);

            push.connect("tcp://127.0.0.1:5550");

            push.send("0");

            for (Process node : nodes) {
                node.waitFor();
            }
        }
    }
}