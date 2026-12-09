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
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public class PubSubRing {
    private static final long READY_INTERVAL_MILLIS = 50;

    public static void main(String[] args) throws Exception {
        if (args.length < 3 || args.length > 4) {
            System.err.println(
                    "Usage: java PubSubRing <process-count> <initial-token> <rounds> [sleep-ms]");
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

        List<String> endpoints = allocateEndpoints(processCount + 1);
        String parentEndpoint = endpoints.get(processCount);
        String javaExecutable = new File(
                new File(System.getProperty("java.home"), "bin"),
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java"
        ).getPath();
        String classPath = System.getProperty("java.class.path");
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < processCount; i++) {
            ids.add(UUID.randomUUID().toString());
        }

        LinkedBlockingQueue<ProcessOutput> outputQueue = new LinkedBlockingQueue<>();
        List<Process> processes = new ArrayList<>();
        List<BufferedReader> readers = new ArrayList<>();

        try (ZContext context = new ZContext()) {
            ZMQ.Socket starter = context.createSocket(SocketType.PUB);
            starter.setLinger(1000);
            starter.bind(parentEndpoint);

            try {
                for (int i = 0; i < processCount; i++) {
                    int predecessor = (i + processCount - 1) % processCount;
                    String parentLink = i == 0 ? parentEndpoint : "";
                    Process process = new ProcessBuilder(
                            javaExecutable,
                            "-cp",
                            classPath,
                            "PubSubNode",
                            "--ring",
                            ids.get(i),
                            endpoints.get(i),
                            endpoints.get(predecessor),
                            ids.get(predecessor),
                            parentLink,
                            Integer.toString(rounds),
                            Long.toString(sleepMillis)
                    ).redirectError(ProcessBuilder.Redirect.INHERIT).start();
                    processes.add(process);

                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
                    readers.add(reader);
                    startOutputReader(i, reader, outputQueue);
                }

                boolean[] ready = new boolean[processCount];
                int readyCount = 0;
                long nextBootMessage = 0;
                while (readyCount < processCount) {
                    long now = System.currentTimeMillis();
                    if (now >= nextBootMessage) {
                        publish(starter, ids.get(processCount - 1), "BOOT");
                        nextBootMessage = now + READY_INTERVAL_MILLIS;
                    }

                    ProcessOutput output = outputQueue.poll(READY_INTERVAL_MILLIS, TimeUnit.MILLISECONDS);
                    if (output != null) {
                        if (output.error != null) {
                            throw new IOException("Could not read output from Node " + ids.get(output.processIndex),
                                    output.error);
                        }
                        if (output.line == null) {
                            throw new IOException("Node " + ids.get(output.processIndex)
                                    + " exited before the ring was ready.");
                        }
                        if (output.line.equals("READY " + ids.get(output.processIndex))
                                && !ready[output.processIndex]) {
                            ready[output.processIndex] = true;
                            readyCount++;
                        } else {
                            throw new IOException("Unexpected startup message from Node "
                                    + ids.get(output.processIndex) + ": " + output.line);
                        }
                    }
                    checkProcessesAlive(processes, ids);
                }

                publish(starter, ids.get(processCount - 1), "TOKEN " + initialToken);

                String finalToken = null;
                while (finalToken == null) {
                    ProcessOutput output = outputQueue.poll(1, TimeUnit.SECONDS);
                    if (output != null) {
                        if (output.error != null) {
                            throw new IOException("Could not read output from Node " + ids.get(output.processIndex),
                                    output.error);
                        }
                        if (output.processIndex == 0 && output.line != null
                                && output.line.startsWith("FINAL ")) {
                            finalToken = output.line.substring("FINAL ".length());
                        } else if (output.line == null && output.processIndex == 0) {
                            throw new IOException("Node " + ids.get(output.processIndex)
                                    + " exited before completing the ring.");
                        } else if (output.line == null) {
                            checkProcessesAlive(processes, ids);
                        } else {
                            throw new IOException("Unexpected message from Node "
                                    + ids.get(output.processIndex) + ": " + output.line);
                        }
                    }
                    checkProcessesAlive(processes, ids);
                }

                for (int i = 0; i < processCount; i++) {
                    if (processes.get(i).waitFor() != 0) {
                        throw new IllegalStateException("Node " + ids.get(i) + " exited with an error.");
                    }
                }
                System.out.println("Final token after " + rounds + " rounds: " + finalToken);
            } finally {
                for (Process process : processes) {
                    if (process.isAlive()) {
                        process.destroyForcibly();
                    }
                }
                for (BufferedReader reader : readers) {
                    reader.close();
                }
                starter.close();
            }
        }
    }

    private static void startOutputReader(
            int processIndex,
            BufferedReader reader,
            LinkedBlockingQueue<ProcessOutput> outputQueue
    ) {
        Thread thread = new Thread(() -> {
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    outputQueue.put(new ProcessOutput(processIndex, line, null));
                }
                outputQueue.put(new ProcessOutput(processIndex, null, null));
            } catch (IOException exception) {
                outputQueue.offer(new ProcessOutput(processIndex, null, exception));
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                outputQueue.offer(new ProcessOutput(processIndex, null,
                        new IOException("Output reader was interrupted.", exception)));
            }
        }, "node-output-" + processIndex);
        thread.setDaemon(true);
        thread.start();
    }

    private static void checkProcessesAlive(List<Process> processes, List<String> ids) {
        for (int i = 0; i < processes.size(); i++) {
            Process process = processes.get(i);
            if (!process.isAlive() && process.exitValue() != 0) {
                throw new IllegalStateException("Node " + ids.get(i) + " exited with code "
                        + process.exitValue() + ".");
            }
        }
    }

    private static void publish(ZMQ.Socket publisher, String topic, String payload) {
        if (!publisher.sendMore(topic) || !publisher.send(payload)) {
            throw new IllegalStateException("Could not publish a message on topic " + topic + ".");
        }
    }

    private static List<String> allocateEndpoints(int count) throws IOException {
        List<ServerSocket> reservations = new ArrayList<>();
        List<String> endpoints = new ArrayList<>();
        try {
            for (int i = 0; i < count; i++) {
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

    private static final class ProcessOutput {
        private final int processIndex;
        private final String line;
        private final IOException error;

        private ProcessOutput(int processIndex, String line, IOException error) {
            this.processIndex = processIndex;
            this.line = line;
            this.error = error;
        }
    }
}
