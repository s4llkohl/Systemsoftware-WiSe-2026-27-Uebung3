import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
public class PubSubRing {

    /*----------Testen mit: java -cp .:jeromq-0.6.0.jar PubSubRing 4 2 500----------*/

    public static void main(String[] args) throws IOException, InterruptedException {
        int numberOfNodes = args.length > 0 ? Integer.parseInt(args[0]) : 4;
        int numberOfRuns = args.length > 1 ? Integer.parseInt(args[1]) : 3;
        long pause = args.length > 2 ? Long.parseLong(args[2]) : 1000;
        int basePort = args.length > 3 ? Integer.parseInt(args[3]) : 5560;

        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        String classpath = System.getProperty("java.class.path");

        List<Process> processes = new ArrayList<>();
        for (int id = 0; id < numberOfNodes; id++) {
            int predecessor = (id - 1 + numberOfNodes) % numberOfNodes;                    //--> Node 0 hat den letzten Node als Vorgänger

            List<String> command = new ArrayList<>(List.of(java, "-cp", classpath, "PubSubNode",
                    String.valueOf(id), String.valueOf(predecessor),
                    endpoint(basePort + id),                               //--> eigener PUB-Endpoint
                    endpoint(basePort + predecessor),                      //--> Pub-Endpoint des Vorgängers
                    String.valueOf(numberOfRuns), String.valueOf(pause)));
            if (id == 0) {
                command.add("0");                                          //--> Token initialisieren
            }

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.inheritIO();
            processes.add(pb.start());
        }

        for (Process p : processes) {
            p.waitFor();
        }
        System.out.println("Ring beendet.");
    }

    private static String endpoint(int port) {
        return "tcp://127.0.0.1:" + port;
    }
}