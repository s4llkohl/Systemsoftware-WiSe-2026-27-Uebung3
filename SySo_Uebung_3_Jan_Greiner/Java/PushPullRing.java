import org.zeromq.SocketType;
import org.zeromq.ZMQ;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class PushPullRing {

    /*----------Testen mit java -cp .:jeromq-0.6.0.jar PushPullRing 4 2 500----------*/

    public static void main(String[] args) throws IOException, InterruptedException {
        int nodes = args.length > 0 ? Integer.parseInt(args[0]) : 4;
        int maxRuns = args.length > 1 ? Integer.parseInt(args[1]) : 3;
        long pause = args.length > 2 ? Long.parseLong(args[2]) : 1000;
        int basePort = args.length > 3 ? Integer.parseInt(args[3]) : 5550;

        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        String classpath = System.getProperty("java.class.path");


        List<Process> processes = new ArrayList<>();
        for (int id = 0; id < nodes; id++) {
            String pullEndpoint = endpoint(basePort + id);
            String pushEndpoint = endpoint(basePort + (id + 1) % nodes);    //--> PULL des Nachfolgers (letzter -> erster)

            ProcessBuilder pb = new ProcessBuilder(java, "-cp", classpath, "PushPullNode",
                    String.valueOf(id), pullEndpoint, pushEndpoint,
                    String.valueOf(maxRuns), String.valueOf(pause));
            pb.inheritIO();
            processes.add(pb.start());
        }


        ZMQ.Context context = ZMQ.context(1);
        ZMQ.Socket feeder = context.socket(SocketType.PUSH);
        feeder.setLinger(5000);
        feeder.connect(endpoint(basePort));
        feeder.send("0");

        //--> Warten, bis sich alle Nodes nach den festgelegten Durchläufen beendet haben
        for (Process p : processes) {
            p.waitFor();
        }

        feeder.close();
        context.term();
        System.out.println("Ring beendet.");
    }

    private static String endpoint(int port) {
        return "tcp://127.0.0.1:" + port;
    }
}