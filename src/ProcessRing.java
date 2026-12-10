import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ProcessRing {
    public static void main(String[] args) throws Exception {
        int nodeCount = 4;
        int max = 10;
        int token = 0;
        String classpath = System.getProperty("java.class.path");
        List<ProcessBuilder> pbList = new ArrayList<>();

        for (int i = 0; i < nodeCount; i++) {
            ProcessBuilder pb = new ProcessBuilder(
                    "java", "-cp", classpath, "Node", String.valueOf(i), String.valueOf(max)
            );
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
            pbList.add(pb);
        }

        List<Process> processes = ProcessBuilder.startPipeline(pbList);

        PrintWriter writer = new PrintWriter(
                processes.get(0).getOutputStream(), true
        );

        Scanner reader = new Scanner(
                processes.get(nodeCount - 1).getInputStream()
        );

        for (int i = 0; i < max; i++) {
            writer.println(token);
            token = reader.nextInt();
            //Thread.sleep(1000);
        }
        writer.close();
        reader.close();
    }
}

