import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PubSubRing {
    public static void main(String[] args) throws Exception {
        int anzahlNodes = 4;
        int maxDurchlaeufe = 5;
        int startPort = 5561;
        int starterPort = 5560;
        String classpath = System.getProperty("java.class.path");
        Process[] nodes = new Process[anzahlNodes];

        try (ZContext context = new ZContext()) {
            ZMQ.Socket starterPub = context.createSocket(SocketType.PUB);
            starterPub.bind("tcp://*:" + starterPort);

            for (int i = 0; i < anzahlNodes; i++) {
                int id = i + 1;
                int ownPort = startPort + i;
                int prevIndex = (i - 1 + anzahlNodes) % anzahlNodes;
                int prevId = prevIndex + 1;
                int prevPort = startPort + prevIndex;

                ProcessBuilder pb = new ProcessBuilder(
                    "java", "-cp", classpath, "PubSubNode",
                    String.valueOf(id),
                    String.valueOf(ownPort),
                    String.valueOf(prevId),
                    String.valueOf(prevPort),
                    String.valueOf(maxDurchlaeufe),
                    String.valueOf(starterPort)
                );
                pb.inheritIO();
                nodes[i] = pb.start();
            }

            Thread.sleep(1500);
            starterPub.send(anzahlNodes + " 1");

            for (Process p : nodes) {
                p.waitFor();
            }
        }
        System.out.println("PubSubRing: Alle Nodes sind fertig!");
    }
}