import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class PubSubRing {

    public static void main(String[] args) throws IOException, InterruptedException {
        int nodes = 4;
        int rounds = 10;
        String address = "tcp://127.0.0.1:720";

        String java = System.getProperty("java.home") + "/bin/java";
        String classpath = System.getProperty("java.class.path");

        List<Process> processes = new ArrayList<>();
        for (int id = 1; id <= nodes; id++) {
            int previous = id - 1;
            if (id == 1) {
                previous = nodes;
            }
            ProcessBuilder builder = new ProcessBuilder(java, "-cp", classpath, "PubSubNode",
                    "" + id, "" + previous, "" + rounds, address);
            builder.inheritIO();
            processes.add(builder.start());
        }

        try (ZContext context = new ZContext()) {
            ZMQ.Socket pub = context.createSocket(SocketType.PUB);
            pub.bind(address + 0);

            // PUB verwirft Nachrichten ohne Abonnenten. Deshalb warten, bis alle Nodes laufen.
            Thread.sleep(3000);

            // Node 1 hört nur auf die ID der letzten Node, also wird sie hier als Topic benutzt.
            pub.send(nodes + " 0");

            for (Process process : processes) {
                process.waitFor();
            }
        }
        System.out.println("Ring beendet");
    }
}
