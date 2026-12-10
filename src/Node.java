import java.util.Scanner;

public class Node {
    public static void main(String[] args) {
        int id = Integer.parseInt(args[0]);
        int max = Integer.parseInt(args[1]);
        Scanner sc = new Scanner(System.in);

        for (int i = 0; i < max; i++) {
            int token = sc.nextInt();
            System.err.println("Node " + id + ": Token " + token);
            token++;
            System.out.println(token);
        }
        sc.close();
    }
}
