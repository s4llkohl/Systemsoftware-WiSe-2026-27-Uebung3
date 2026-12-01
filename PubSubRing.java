package org.example;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class PubSubRing {
    public static void main(String[] args) throws Exception {
        int numNodes = args.length >= 1 ? Integer.parseInt(args[0]) : 4;
        int maxRounds = args.length >= 2 ? Integer.parseInt(args[1]) : 20;
        long sleepMs = args.length >= 3 ? Long.parseLong(args[2]) : 300L;
        int basePort = 7100;

        String javaBin = ProcessHandle.current().info().command().orElse("java");
        String classpath = System.getProperty("java.class.path");

        List<Process> processes = new ArrayList<>();
        for (int i = 0; i < numNodes; i++) {
            int prevId = (i - 1 + numNodes) % numNodes;
            int pubPort = basePort + i;
            int prevPubPort = basePort + prevId;
            boolean isSeed = (i == 0);

            ProcessBuilder pb = new ProcessBuilder(
                    javaBin,
                    "-cp",
                    classpath,
                    "org.example.PubSubNode",
                    Integer.toString(i),
                    Integer.toString(prevId),
                    Integer.toString(pubPort),
                    Integer.toString(prevPubPort),
                    Integer.toString(maxRounds),
                    Long.toString(sleepMs),
                    Boolean.toString(isSeed)
            );
            pb.inheritIO();
            processes.add(pb.start());
        }

        for (Process p : processes) {
            boolean finished = p.waitFor(10, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
            }
        }

        System.out.println("PubSubRing beendet.");
    }
}