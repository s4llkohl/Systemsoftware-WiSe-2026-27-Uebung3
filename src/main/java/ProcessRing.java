import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ProcessRing {

    public static void main(String[] args) throws IOException, InterruptedException {
        int nodes = 4;
        int rounds = 10;

        String java = System.getProperty("java.home") + "/bin/java";
        String classpath = System.getProperty("java.class.path");

        List<ProcessBuilder> builders = new ArrayList<>();
        for (int id = 1; id <= nodes; id++) {
            ProcessBuilder builder = new ProcessBuilder(java, "-cp", classpath, "Node", "" + id, "" + rounds);
            builder.redirectError(ProcessBuilder.Redirect.INHERIT); //
            builders.add(builder);
        }

        // Verbindet die Ausgabe jeder Node über eine anonyme Pipe mit der Eingabe der nächsten.
        List<Process> processes = ProcessBuilder.startPipeline(builders);

        // Eingabe der ersten und Ausgabe der letzten Node
        PrintWriter toFirst = new PrintWriter(processes.get(0).getOutputStream(), true);
        Scanner fromLast = new Scanner(processes.get(nodes - 1).getInputStream());

        // Der Hauptprozess schließt den Ring: Token der letzten Node an die erste weitergeben.
        int token = 0;
        for (int i = 0; i < rounds; i++) {
            toFirst.println(token);
            token = fromLast.nextInt();
        }

        for (Process process : processes) {
            process.waitFor();
        }
        System.out.println("Ring beendet, letzter Token: " + token);
    }
}
