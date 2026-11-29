import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PubSubRing {
    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length != 3) {
            System.err.println("Aufruf: java PubSubRing <Anzahl Nodes> <Durchläufe> <Starttoken>");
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
            ZMQ.Socket[] steuerung = new ZMQ.Socket[anzahlNodes];
            String[] pubAdressen = new String[anzahlNodes];
            for (int i = 0; i < anzahlNodes; i++) {
                steuerung[i] = kontext.createSocket(SocketType.PAIR);
                steuerung[i].setReceiveTimeOut(PubSubNode.EMPFANGS_TIMEOUT);
                String adresse = PubSubNode.binden(steuerung[i]);
                int vorgaenger = i == 0 ? anzahlNodes : i;
                prozesse.add(new ProcessBuilder(java, "-cp", klassenpfad, "PubSubNode",
                        Integer.toString(i + 1), args[1], Integer.toString(vorgaenger), adresse).inheritIO().start());
                pubAdressen[i] = PubSubNode.empfangen(steuerung[i]);
            }

            if (durchlaeufe > 0) {
                for (int i = 0; i < anzahlNodes; i++) {
                    steuerung[i].send(pubAdressen[i == 0 ? anzahlNodes - 1 : i - 1]);
                }
                steuerung[0].send(token);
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

// javac -encoding UTF-8 -cp "jeromq-0.6.0.jar" PubSubNode.java PubSubRing.java java -cp ".;jeromq-0.6.0.jar;jnacl-1.0.0.jar" PubSubRing 3 3 5