import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class PushPullRing {

    public static void main(String[] args) throws IOException, InterruptedException {
        int nodes = 4;
        int rounds = 10;
        String address = "tcp://127.0.0.1:710";

        String java = System.getProperty("java.home") + "/bin/java";
        String classpath = System.getProperty("java.class.path");

        List<Process> processes = new ArrayList<>();
        for (int id = 1; id <= nodes; id++) {
            int next = id + 1;
            if (id == nodes) {
                next = 1;
            }
            ProcessBuilder builder = new ProcessBuilder(java, "-cp", classpath, "PushPullNode",
                    "" + id, "" + rounds, address + id, address + next);
            builder.inheritIO();
            processes.add(builder.start());
        }

        try (ZContext context = new ZContext()) {
            // Ersten Token an Node 1 schicken. ZeroMQ puffert ihn, bis Node 1 bereit ist.
            ZMQ.Socket push = context.createSocket(SocketType.PUSH);
            push.connect(address + 1);
            push.send("0");

            for (Process process : processes) {
                process.waitFor();
            }
        }
        System.out.println("Ring beendet");
    }
}
