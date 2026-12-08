
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PubSubRing {

    public static void main(String[] args)
            throws IOException, InterruptedException {

        int numberOfNodes = Integer.parseInt(args[0]);
        int maxToken = Integer.parseInt(args[1]);

        if (numberOfNodes < 2) {
            throw new IllegalArgumentException(
                    "Der Ring benötigt mindestens zwei Nodes."
            );
        }

        int basePort = 5555;

        String javaExecutable = Path.of(
                System.getProperty("java.home"),
                "bin",
                System.getProperty("os.name").startsWith("Windows")
                        ? "java.exe" : "java"
        ).toString();

        String classpath = System.getProperty("java.class.path");

        List<String> ids = new ArrayList<>();
        List<String> addresses = new ArrayList<>();

        List<Process> processes = new ArrayList<>();
        List<BufferedReader> readers = new ArrayList<>();

        for (int i = 0; i < numberOfNodes; i++) {

            ids.add(UUID.randomUUID().toString());

            addresses.add(
                    "tcp://127.0.0.1:" + (basePort + i)
            );
        }

        for (int i = 0; i < numberOfNodes; i++) {

            int predecessor = (i - 1 + numberOfNodes)
                    % numberOfNodes;

            boolean firstNode = (i == 0);

            ProcessBuilder builder = new ProcessBuilder(
                    javaExecutable,
                    "-cp",
                    classpath,
                    PubSubNode.class.getName(),

                    ids.get(i),

                    ids.get(predecessor),

                    addresses.get(i),

                    addresses.get(predecessor),

                    String.valueOf(maxToken),

                    String.valueOf(numberOfNodes),

                    "0",

                    String.valueOf(firstNode)
            );

            builder.redirectError(ProcessBuilder.Redirect.INHERIT);

            Process process = builder.start();

            processes.add(process);

            readers.add(new BufferedReader(
                    new InputStreamReader(
                            process.getInputStream()
                    )
            ));
        }

        for (BufferedReader reader : readers) {

            String ready = reader.readLine();

            if (!"READY".equals(ready)) {
                throw new IOException(
                        "Ein Node konnte nicht gestartet werden."
                );
            }
        }

        Thread.sleep(1500);

        for (Process process : processes) {
            process.waitFor();
        }

        System.out.println("PubSubRing beendet.");
    }
}
