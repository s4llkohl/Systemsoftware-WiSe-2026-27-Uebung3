package org.example;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;

public class ProcessRing {

    public static void main(String[] args) throws Exception {
        int numNodes = args.length >= 1 ? Integer.parseInt(args[0]) : 4;
        int maxRounds = args.length >= 2 ? Integer.parseInt(args[1]) : 20;
        long sleepMs = args.length >= 3 ? Long.parseLong(args[2]) : 500L;

        String javaBin = ProcessHandle.current()
                .info()
                .command()
                .orElse("java");
        String classpath = System.getProperty("java.class.path");

        List<Process> processes = new ArrayList<>();
        for (int i = 0; i < numNodes; i++) {
            ProcessBuilder pb = new ProcessBuilder(
                    javaBin,
                    "-cp",
                    classpath,
                    "org.example.Node",
                    Integer.toString(i),
                    Integer.toString(maxRounds),
                    Long.toString(sleepMs)
            );
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
            processes.add(pb.start());
        }

        List<Thread> forwardThreads = new ArrayList<>();

        // Node (n-1) -> Node 0
        BufferedWriter node0In = new BufferedWriter(
                new OutputStreamWriter(processes.get(0).getOutputStream())
        );
        BufferedReader lastNodeOut = new BufferedReader(
                new InputStreamReader(processes.get(numNodes - 1).getInputStream())
        );

        // Initialen Token in den ersten Prozess einspeisen
        node0In.write("0");
        node0In.newLine();
        node0In.flush();

        for (int i = 0; i < numNodes - 1; i++) {
            InputStream srcOut = processes.get(i).getInputStream();
            OutputStream dstIn = processes.get(i + 1).getOutputStream();
            Thread t = new Thread(() -> pipeStream(srcOut, dstIn), "pipe-" + i + "-to-" + (i + 1));
            t.start();
            forwardThreads.add(t);
        }

        // letzter Node -> erster Node
        Thread feedbackThread = new Thread(() -> {
            try {
                String msg;
                while ((msg = lastNodeOut.readLine()) != null) {
                    node0In.write(msg);
                    node0In.newLine();
                    node0In.flush();
                }
            } catch (IOException ignored) {
            } finally {
                try {
                    node0In.close();
                } catch (IOException ignored) {
                }
            }
        }, "pipe-last-to-first");
        feedbackThread.start();
        forwardThreads.add(feedbackThread);

        for (Process p : processes) {
            p.waitFor();
        }
        for (Thread t : forwardThreads) {
            t.join(1000);
        }

        System.out.println("ProcessRing beendet.");
    }

    private static void pipeStream(InputStream in, OutputStream out) {
        try (
                BufferedReader reader = new BufferedReader(new InputStreamReader(in));
                BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(out))
        ) {
            String line;
            while ((line = reader.readLine()) != null) {
                writer.write(line);
                writer.newLine();
                writer.flush();
            }
        } catch (IOException ignored) {
        }
    }
}
