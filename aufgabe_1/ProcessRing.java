import java.io.*;

public class ProcessRing {
    public static void main(String[] args) throws Exception {
        int anzahlNodes = 4;
        int maxDurchlaeufe = 5;
        Process[] nodes = new Process[anzahlNodes];

        for (int i = 0; i < anzahlNodes; i++) {
            ProcessBuilder pb = new ProcessBuilder(
                "java", "Node", String.valueOf(i + 1), String.valueOf(maxDurchlaeufe)
            );
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
            nodes[i] = pb.start();
        }

        OutputStream startPipe = nodes[0].getOutputStream();
        startPipe.write("1\n".getBytes());
        startPipe.flush();

        for (int i = 0; i < anzahlNodes; i++) {
            Process sender = nodes[i];
            Process empfaenger = nodes[(i + 1) % anzahlNodes];
            verbindePipes(sender.getInputStream(), empfaenger.getOutputStream());
        }

        for (Process p : nodes) {
            p.waitFor();
        }
        System.out.println("ProcessRing: Alle Nodes sind fertig!");
    }

    private static void verbindePipes(InputStream from, OutputStream to) {
        Thread pipeVerbindung = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(from))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    to.write((line + "\n").getBytes());
                    to.flush();
                }
            } catch (IOException e) {
            }
        });
        pipeVerbindung.setDaemon(true);
        pipeVerbindung.start();
    }
}