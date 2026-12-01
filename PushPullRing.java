package org.example;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullRing {
    public static void main(String[] args) throws Exception {
        int numNodes = args.length >= 1 ? Integer.parseInt(args[0]) : 4;
        int maxRounds = args.length >= 2 ? Integer.parseInt(args[1]) : 20;
        long sleepMs = args.length >= 3 ? Long.parseLong(args[2]) : 300L;
        int basePort = 6000;

        String javaBin = ProcessHandle.current().info().command().orElse("java");
        String classpath = System.getProperty("java.class.path");

        List<Process> processes = new ArrayList<>();
        for (int i = 0; i < numNodes; i++) {
            int pullPort = basePort + i;
            int nextPushPort = basePort + ((i + 1) % numNodes);

            ProcessBuilder pb = new ProcessBuilder(
                    javaBin,
                    "-cp",
                    classpath,
                    "org.example.PushPullNode",
                    Integer.toString(i),
                    Integer.toString(pullPort),
                    Integer.toString(nextPushPort),
                    Integer.toString(maxRounds),
                    Long.toString(sleepMs)
            );
            pb.inheritIO();
            processes.add(pb.start());
        }

        // Kurz warten, bis alle PULL-Sockets gebunden sind
        Thread.sleep(400);

        // Initialen Token über einen PUSH-Socket an Node 0 senden
        try (ZContext context = new ZContext()) {
            ZMQ.Socket injector = context.createSocket(SocketType.PUSH);
            injector.setSendTimeOut(500);
            injector.connect("tcp://127.0.0.1:" + basePort);
            Thread.sleep(150);
            injector.send("0", 0);
            Thread.sleep(150);
        }

        // Auf alle Node-Prozesse warten (mit Sicherheits-Fallback)
        for (Process p : processes) {
            boolean finished = p.waitFor(15, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
            }
        }

        System.out.println("PushPullRing beendet.");
    }
}