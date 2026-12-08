import java.util.Scanner;

public class Node {

    public static void main(String[] args) {

        int id = Integer.parseInt(args[0]);
        int maxRounds = Integer.parseInt(args[1]);

        Scanner scanner = new Scanner(System.in);

        for (int i = 0; i < maxRounds; i++) {

            int token = scanner.nextInt();

            System.err.println("Node " + id + ": Token " + token);

            token++;

            System.out.println(token);
            System.out.flush();
        }

        scanner.close();
    }
}
