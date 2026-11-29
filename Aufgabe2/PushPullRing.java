import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullRing {
    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length != 3) {
            System.err.println("Aufruf: java PushPullRing <Anzahl Nodes> <Durchläufe> <Starttoken>");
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
        List<Process> prozesse = new ArrayList<>();
        try (ZContext kontext = new ZContext()) {
            ZMQ.Socket anmeldung = kontext.createSocket(SocketType.PULL);
            anmeldung.setReceiveTimeOut(PushPullNode.EMPFANGS_TIMEOUT);
            String meldeadresse = PushPullNode.binden(anmeldung);

            String erster = "";
            String nachfolger = "";
            // Zuerst Node 1 starten, dann die übrigen in umgekehrter Reihenfolge.
            for (int i = 0; i < anzahlNodes; i++) {
                int id = i == 0 ? 1 : anzahlNodes - i + 1;
                prozesse.add(new ProcessBuilder(java, "-cp", klassenpfad, "PushPullNode",
                        Integer.toString(id), args[1], nachfolger, meldeadresse).inheritIO().start());
                nachfolger = PushPullNode.empfangen(anmeldung);
                if (id == 1) {
                    erster = nachfolger;
                }
            }

            if (durchlaeufe > 0) {
                ZMQ.Socket start = kontext.createSocket(SocketType.PUSH);
                start.connect(erster);
                start.send(nachfolger);
                start.send(token);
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

//javac -encoding UTF-8 -cp "jeromq-0.6.0.jar" PushPullNode.java PushPullRing.java 
// java -cp ".;jeromq-0.6.0.jar;jnacl-1.0.0.jar" PushPullRing 3 3 5
