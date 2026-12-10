import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;

public class ProcessRing {

    /*----------Testen mit javac -cp jeromq-0.6.0.jar *.java / java ProcessRing 4 2 500----------*/

    public static void main(String[] args) throws IOException, InterruptedException {
        int numberOfNodes = args.length > 0 ? Integer.parseInt(args[0]) : 4;
        int numberOfRuns = args.length > 1 ? Integer.parseInt(args[1]) : 3;
        long pause = args.length > 2 ? Long.parseLong(args[2]) : 1000; //--> Zur Veranschaulichung im ActivityMonitor

        //--> Gleiche JVM und gleicher Classpath wie dieser Prozess
        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        String classpath = System.getProperty("java.class.path");

        //--> Ein ProcessBuilder pro Node, die ID wird als Argument übergeben
        List<ProcessBuilder> builders = new ArrayList<>();
        for (int id = 0; id < numberOfNodes; id++) {
            ProcessBuilder pb = new ProcessBuilder(java, "-cp", classpath, "Node",
                    String.valueOf(id), String.valueOf(numberOfRuns), String.valueOf(pause)); //--> Shell Executable.
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
            builders.add(pb);
        }


        List<Process> processes = ProcessBuilder.startPipeline(builders);
        Process first = processes.get(0);
        Process last = processes.get(numberOfNodes - 1);

        BufferedWriter toFirst = new BufferedWriter(new OutputStreamWriter(first.getOutputStream()));
        BufferedReader fromLast = new BufferedReader(new InputStreamReader(last.getInputStream()));

        /*----------Token initialisiert----------*/
        toFirst.write("0\n");
        toFirst.flush();

        for (int run = 1; run < numberOfRuns; run++) {
            String token = fromLast.readLine();
            if (token == null) {
                break;
            }
            toFirst.write(token + "\n");
            toFirst.flush();
        }

        String finalToken = fromLast.readLine();
        System.out.println("Ring beendet. Letzter Token: " + finalToken);

        for (Process p : processes) {
            p.waitFor();
        }
    }
}