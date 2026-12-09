import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

public class ProcessRing {
    public static void main(String[] args) throws Exception {
        if (args.length < 3 || args.length > 4) {
            System.err.println(
                    "Usage: java ProcessRing <process-count> <initial-token> <rounds> [sleep-ms]");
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

        String javaExecutable = new File(
                new File(System.getProperty("java.home"), "bin"),
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java"
        ).getPath();
        String classPath = System.getProperty("java.class.path");
        List<Process> processes = new ArrayList<>();
        try {
            for (int i = 0; i < processCount; i++) {
                ProcessBuilder builder = new ProcessBuilder(
                        javaExecutable,
                        "-cp",
                        classPath,
                        "Node",
                        "--ring",
                        UUID.randomUUID().toString(),
                        Integer.toString(rounds),
                        Long.toString(sleepMillis)
                ).redirectError(ProcessBuilder.Redirect.INHERIT);
                processes.add(builder.start());
            }
        } catch (IOException exception) {
            for (Process process : processes) {
                process.destroyForcibly();
            }
            throw exception;
        }

        try (BufferedWriter firstInput = new BufferedWriter(
                new OutputStreamWriter(processes.get(0).getOutputStream(), StandardCharsets.UTF_8))) {
            firstInput.write(Long.toString(initialToken));
            firstInput.newLine();
            firstInput.flush();

            List<Thread> relays = new ArrayList<>();
            AtomicReference<String> finalToken = new AtomicReference<>();
            AtomicReference<IOException> relayFailure = new AtomicReference<>();
            for (int i = 0; i < processCount - 1; i++) {
                relays.add(createRelay(
                        processes.get(i),
                        processes.get(i + 1),
                        rounds,
                        relayFailure,
                        "ring-link-" + i
                ));
            }
            relays.add(createRingClosingRelay(
                    processes.get(processCount - 1),
                    firstInput,
                    rounds,
                    finalToken,
                    relayFailure
            ));

            for (Thread relay : relays) {
                relay.start();
            }
            for (Thread relay : relays) {
                relay.join();
            }

            for (Process process : processes) {
                if (process.waitFor() != 0) {
                    throw new IllegalStateException("A Node process exited with an error.");
                }
            }
            if (relayFailure.get() != null) {
                throw new IOException("A pipe relay failed.", relayFailure.get());
            }
            if (finalToken.get() == null) {
                throw new IOException("The final token was not received from the ring.");
            }
            System.out.println("Final token after " + rounds + " rounds: " + finalToken.get());
        }
    }

    private static Thread createRelay(
            Process source,
            Process destination,
            int expectedLines,
            AtomicReference<IOException> failure,
            String threadName
    ) {
        return new Thread(() -> {
            try (BufferedReader input = new BufferedReader(
                    new InputStreamReader(source.getInputStream(), StandardCharsets.UTF_8));
                 BufferedWriter output = new BufferedWriter(
                         new OutputStreamWriter(destination.getOutputStream(), StandardCharsets.UTF_8))) {
                int lines = 0;
                String line;
                while ((line = input.readLine()) != null) {
                    output.write(line);
                    output.newLine();
                    output.flush();
                    lines++;
                }
                if (lines != expectedLines) {
                    throw new IOException("Expected " + expectedLines + " tokens, received " + lines + ".");
                }
            } catch (IOException exception) {
                failure.compareAndSet(null, exception);
            }
        }, threadName);
    }

    private static Thread createRingClosingRelay(
            Process last,
            BufferedWriter firstInput,
            int rounds,
            AtomicReference<String> finalToken,
            AtomicReference<IOException> failure
    ) {
        return new Thread(() -> {
            try (BufferedReader input = new BufferedReader(
                    new InputStreamReader(last.getInputStream(), StandardCharsets.UTF_8))) {
                for (int iteration = 1; iteration <= rounds; iteration++) {
                    String token = input.readLine();
                    if (token == null) {
                        throw new IOException("The last Node exited before sending all tokens.");
                    }
                    if (iteration < rounds) {
                        firstInput.write(token);
                        firstInput.newLine();
                        firstInput.flush();
                    } else {
                        finalToken.set(token);
                    }
                }
                if (input.readLine() != null) {
                    throw new IOException("The last Node sent more tokens than expected.");
                }
            } catch (IOException exception) {
                failure.compareAndSet(null, exception);
            }
        }, "ring-closing-link");
    }
}
