public class PubSubRing {
    public static void main() throws Exception {
        int nodeCount = 4;
        int max = 10;
        int basePort = 1000;
        String classpath = System.getProperty("java.class.path");

        for (int i = 0; i < nodeCount; i++) {
            int previousId = (i + nodeCount - 1) % nodeCount;
            String ownAddress = "tcp://127.0.0.1:" + (basePort + i);
            String previousAddress = "tcp://127.0.0.1:" + (basePort + previousId);

            ProcessBuilder pb = new ProcessBuilder(
                    "java", "-cp", classpath, "PubSubNode",
                    String.valueOf(i), String.valueOf(max), ownAddress,
                    previousAddress, String.valueOf(previousId)
            );
            pb.inheritIO();
            pb.start();
        }
    }
}

