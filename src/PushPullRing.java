
import org.zeromq.ZMQ;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class PushPullRing {

    public static void main(String[] args)
            throws IOException, InterruptedException {

        int numberOfNodes = Integer.parseInt(args[0]);
        int maxToken = Integer.parseInt(args[1]);

        int sleepMillis = args.length > 2
                ? Integer.parseInt(args[2]) : 0;

        int basePort = 5555;

        String javaExecutable = Path.of(
                System.getProperty("java.home"),
                "bin",
                System.getProperty("os.name").startsWith("Windows")
                        ? "java.exe" : "java"
        ).toString();

        String classpath = System.getProperty("java.class.path");

        List<Process> processes = new ArrayList<>();
        List<BufferedReader> readers = new ArrayList<>();

        for (int i = 0; i < numberOfNodes; i++) {

            int ownPort = basePort + i;

            int nextPort = basePort
                    + (i + 1) % numberOfNodes;

            String ownAddress =
                    "tcp://127.0.0.1:" + ownPort;

            String nextAddress =
                    "tcp://127.0.0.1:" + nextPort;

            ProcessBuilder builder = new ProcessBuilder(
                    javaExecutable,
                    "-cp",
                    classpath,
                    PushPullNode.class.getName(),
                    ownAddress,
                    nextAddress,
                    String.valueOf(maxToken),
                    String.valueOf(numberOfNodes),
                    String.valueOf(sleepMillis)
            );

            builder.redirectError(ProcessBuilder.Redirect.INHERIT);

            Process process = builder.start();

            processes.add(process);

            readers.add(new BufferedReader(
                    new InputStreamReader(process.getInputStream())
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

        ZMQ.Context context = ZMQ.context(1);

        ZMQ.Socket initialSender =
                context.socket(ZMQ.PUSH);

        initialSender.setLinger(1000);

        initialSender.connect(
                "tcp://127.0.0.1:" + basePort
        );

        initialSender.send("0");

        initialSender.close();
        context.term();

        for (Process process : processes) {
            process.waitFor();
        }

        System.out.println("PushPullRing beendet.");
    }
}

