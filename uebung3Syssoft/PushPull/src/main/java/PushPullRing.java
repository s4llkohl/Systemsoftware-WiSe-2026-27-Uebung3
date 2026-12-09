import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PushPullRing {
    public static void main(String[] args) throws Exception {
        if (args.length < 3 || args.length > 4) {
            System.err.println(
                    "Usage: java PushPullRing <process-count> <initial-token> <rounds> [sleep-ms]");
            System.exit(1);
        }

        int processCount = Integer.parseInt(args[0]);
        long initialToken = Long.parseLong(args[1]);
        int rounds = Integer.parseInt(args[2]);
        long sleepMillis = args.length == 4 ? Long.parseLong(args[3]) : 0;
        if (processCount < 2 || rounds < 1 || sleepMillis < 0) {
            throw new IllegalArgumentException(
                    "process-count must be at least 2, rounds positive, and sleep-ms non-negative.");
        }

        List<String> endpoints = allocateEndpoints(processCount);
        String javaExecutable = new File(
                new File(System.getProperty("java.home"), "bin"),
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java"
        ).getPath();
        String classPath = System.getProperty("java.class.path");
        List<Process> processes = new ArrayList<>();
        List<BufferedReader> processOutputs = new ArrayList<>();
        List<String> ids = new ArrayList<>();

        try {
            for (int i = 0; i < processCount; i++) {
                String id = UUID.randomUUID().toString();
                ids.add(id);
                String nextEndpoint = endpoints.get((i + 1) % processCount);
                Process process = new ProcessBuilder(
                        javaExecutable,
                        "-cp",
                        classPath,
                        "PushPullNode",
                        "--ring",
                        id,
                        endpoints.get(i),
                        nextEndpoint,
                        Integer.toString(rounds),
                        Long.toString(sleepMillis),
                        Boolean.toString(i == 0)
                ).redirectError(ProcessBuilder.Redirect.INHERIT).start();
                processes.add(process);
                processOutputs.add(new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8)));
            }

            for (int i = 0; i < processCount; i++) {
                String readyMessage = processOutputs.get(i).readLine();
                if (!("READY " + ids.get(i)).equals(readyMessage)) {
                    throw new IOException("Node " + ids.get(i) + " failed to initialize its sockets.");
                }
            }

            String finalMessage;
            try (ZContext context = new ZContext()) {
                ZMQ.Socket initialSender = context.createSocket(SocketType.PUSH);
                initialSender.setLinger(0);
                initialSender.connect(endpoints.get(0));
                initialSender.send(Long.toString(initialToken));

                finalMessage = processOutputs.get(0).readLine();
                initialSender.close();
            }

            for (int i = 0; i < processCount; i++) {
                if (processes.get(i).waitFor() != 0) {
                    throw new IllegalStateException("Node " + ids.get(i) + " exited with an error.");
                }
            }

            if (finalMessage == null || !finalMessage.startsWith("FINAL ")) {
                throw new IOException("The first Node did not return the final token.");
            }
            System.out.println("Final token after " + rounds + " rounds: "
                    + finalMessage.substring("FINAL ".length()));
        } finally {
            for (Process process : processes) {
                if (process.isAlive()) {
                    process.destroyForcibly();
                }
            }
            for (BufferedReader output : processOutputs) {
                output.close();
            }
        }
    }

    private static List<String> allocateEndpoints(int processCount) throws IOException {
        List<String> endpoints = new ArrayList<>();
        List<ServerSocket> reservations = new ArrayList<>();
        try {
            for (int i = 0; i < processCount; i++) {
                reservations.add(new ServerSocket(0));
            }
            for (ServerSocket socket : reservations) {
                endpoints.add("tcp://127.0.0.1:" + socket.getLocalPort());
            }
        } finally {
            for (ServerSocket socket : reservations) {
                socket.close();
            }
        }
        return endpoints;
    }
}
