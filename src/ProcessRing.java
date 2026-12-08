
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ProcessRing {

    public static void main(String[] args)
            throws IOException, InterruptedException {

        int numberOfNodes = Integer.parseInt(args[0]);
        int maxRounds = Integer.parseInt(args[1]);

        String java = Path.of(
                System.getProperty("java.home"),
                "bin",
                System.getProperty("os.name").startsWith("Windows")
                        ? "java.exe" : "java"
        ).toString();

        String classpath = System.getProperty("java.class.path");

        List<Process> processes = new ArrayList<>();

        for (int i = 0; i < numberOfNodes; i++) {

            ProcessBuilder builder = new ProcessBuilder(
                    java,
                    "-cp",
                    classpath,
                    "Node",
                    String.valueOf(maxRounds)
            );

            builder.redirectError(ProcessBuilder.Redirect.INHERIT);

            processes.add(builder.start());
        }


        // 2. Pipes miteinander verbinden
        for (int i = 0; i < numberOfNodes; i++) {

            Process current = processes.get(i);
            Process next = processes.get((i + 1) % numberOfNodes);

            Thread pipeThread = new Thread(() -> {

                try (
                        InputStream in = current.getInputStream();
                        OutputStream out = next.getOutputStream()
                ) {
                    byte[] buffer = new byte[1024];
                    int bytesRead;

                    while ((bytesRead = in.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                        out.flush();
                    }

                } catch (IOException e) {
                    e.printStackTrace();
                }
            });

            pipeThread.start();
        }


        OutputStream firstInput =
                processes.get(0).getOutputStream();

        firstInput.write("0\n".getBytes());
        firstInput.flush();

        for (Process process : processes) {
            process.waitFor();
        }

        System.out.println("Tokenring beendet.");
    }
}
