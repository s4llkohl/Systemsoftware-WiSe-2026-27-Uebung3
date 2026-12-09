import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class ProcessRing {
    public static void main(String[] args) throws Exception {
        int n = 4;
        int rounds = 5;

        List<ProcessBuilder> builders = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ProcessBuilder pb = new ProcessBuilder("java", "-cp",
                    System.getProperty("java.class.path"), "Node", String.valueOf(i), String.valueOf(rounds));
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
            builders.add(pb);
        }

        List<Process> procs = ProcessBuilder.startPipeline(builders);
        OutputStream toFirst = procs.get(0).getOutputStream();
        InputStream fromLast = procs.get(n - 1).getInputStream();

        toFirst.write("0\n".getBytes());
        toFirst.flush();

        try {
            int b;
            while ((b = fromLast.read()) != -1) {
                toFirst.write(b);
                toFirst.flush();
            }
        } catch (Exception e) {
        }
    }
}
