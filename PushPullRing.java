import java.util.ArrayList;
import java.util.List;

import org.zeromq.ZContext;
import org.zeromq.ZMQ;
import org.zeromq.SocketType;

public class PushPullRing {

    public static void main(String[] args) throws Exception {

        int numberOfNodes = 4;
        int maxRounds = 10;

        List<Process> processes = new ArrayList<>();

        for (int i = 1; i <= numberOfNodes; i++) {

            int nextId = (i % numberOfNodes) + 1;

            ProcessBuilder builder = new ProcessBuilder(
                    "java",
                    "-cp",
                    System.getProperty("java.class.path"),
                    "PushPullNode",
                    String.valueOf(i),
                    String.valueOf(nextId),
                    String.valueOf(maxRounds)
            );

            builder.inheritIO();

            processes.add(builder.start());
        }

        try (ZContext context = new ZContext()) {

            context.setLinger(-1);

            ZMQ.Socket push = context.createSocket(SocketType.PUSH);

            push.connect("tcp://127.0.0.1:5001");

            push.send("0");
        }

        for (Process process : processes) {
            process.waitFor();
        }
    }
}
