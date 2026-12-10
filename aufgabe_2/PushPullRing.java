import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullRing {
    public static void main(String[] args) throws Exception {
        int anzahlNodes = 4;
        int maxDurchlaeufe = 5;
        int startPort = 5551;
        String classpath = System.getProperty("java.class.path");
        Process[] nodes = new Process[anzahlNodes];

        try (ZContext context = new ZContext()) {
            for (int i = 0; i < anzahlNodes; i++) {
                int id = i + 1;
                int ownPort = startPort + i;
                int nextPort = startPort + ((i + 1) % anzahlNodes);

                ProcessBuilder pb = new ProcessBuilder(
                    "java", "-cp", classpath, "PushPullNode",
                    String.valueOf(id),
                    String.valueOf(ownPort),
                    String.valueOf(nextPort),
                    String.valueOf(maxDurchlaeufe)
                );
                pb.inheritIO();
                nodes[i] = pb.start();
            }

            Thread.sleep(2000);

            ZMQ.Socket starter = context.createSocket(SocketType.PUSH);
            starter.connect("tcp://127.0.0.1:" + startPort);
            starter.send("1");

            for (Process p : nodes) {
                p.waitFor();
            }
        }
        System.out.println("PushPullRing: Alle Nodes sind fertig!");
    }
}