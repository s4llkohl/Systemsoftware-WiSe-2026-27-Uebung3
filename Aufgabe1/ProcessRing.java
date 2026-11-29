import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ProcessRing {
    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length != 3) {
            System.err.println("Aufruf: java ProcessRing <Anzahl Nodes> <Durchläufe> <Starttoken>");
            System.exit(1);
        }

        int anzahlNodes = Integer.parseInt(args[0]);
        int durchlaeufe = Integer.parseInt(args[1]);
        String token = Integer.toString(Integer.parseInt(args[2]));
        if (anzahlNodes < 2 || durchlaeufe < 0) {
            throw new IllegalArgumentException("Mindestens zwei Nodes und eine nichtnegative Anzahl an Durchläufen angeben.");
        }

        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String klassenpfad = System.getProperty("java.class.path");
        List<ProcessBuilder> nodes = new ArrayList<>();
        for (int i = 0; i < anzahlNodes; i++) {
            nodes.add(new ProcessBuilder(java, "-cp", klassenpfad, "Node",
                    Integer.toString(i + 1), args[1]).redirectError(ProcessBuilder.Redirect.INHERIT));
        }

        List<Process> prozesse = ProcessBuilder.startPipeline(nodes);
        Process erster = prozesse.get(0);
        Process letzter = prozesse.get(anzahlNodes - 1);
        try (BufferedWriter zumErsten = new BufferedWriter(new OutputStreamWriter(erster.getOutputStream()));
             BufferedReader vomLetzten = new BufferedReader(new InputStreamReader(letzter.getInputStream()))) {
            for (int i = 0; i < durchlaeufe; i++) {
                zumErsten.write(token);
                zumErsten.newLine();
                zumErsten.flush();

                token = vomLetzten.readLine();
                if (token == null) {
                    throw new IOException("Der Tokenring wurde vorzeitig beendet.");
                }
            }

            for (Process prozess : prozesse) {
                if (prozess.waitFor() != 0) {
                    throw new IOException("Ein Node wurde mit einem Fehler beendet.");
                }
            }
        } finally {
            for (Process prozess : prozesse) {
                prozess.destroy();
            }
        }
    }
}

// javac -encoding UTF-8 Node.java ProcessRing.java java ProcessRing 3 3 5
