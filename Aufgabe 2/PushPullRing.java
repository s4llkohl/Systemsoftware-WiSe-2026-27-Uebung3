import org.zeromq.ZMQ;
import java.util.ArrayList;
import java.util.List;

public class PushPullRing {
    public static void main(String[] args) throws Exception {
        int n = 4;
        int rounds = 5;

        List<Process> procs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            procs.add(new ProcessBuilder("java", "-cp", System.getProperty("java.class.path"),
                    "PushPullNode", String.valueOf(i), String.valueOf(n), String.valueOf(rounds))
                    .inheritIO().start());
        }

        ZMQ.Context ctx = ZMQ.context(1);
        ZMQ.Socket start = ctx.socket(ZMQ.PUSH);
        start.setLinger(5000);
        start.connect("tcp://127.0.0.1:5550");
        start.send("0");
        start.close();
        ctx.term();

        for (Process p : procs) {
            p.waitFor();
        }
    }
}
