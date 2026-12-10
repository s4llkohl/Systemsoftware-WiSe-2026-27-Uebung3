import java.util.Scanner;

public class Node {

    public static void main(String[] args) throws InterruptedException {
        // System.in ist die Pipe vom Vorgänger, System.out die Pipe zum Nachfolger.
        // Startet man Node allein, sind es Tastatur und Konsole.
        Scanner in = new Scanner(System.in);
        int id;
        int rounds;

        if (args.length == 2) {
            // von ProcessRing gestartet
            id = Integer.parseInt(args[0]);
            rounds = Integer.parseInt(args[1]);
        } else {
            // allein gestartet
            System.out.print("ID: ");
            id = in.nextInt();
            System.out.print("Durchlaeufe: ");
            rounds = in.nextInt();
            System.out.println("Jetzt pro Durchlauf einen Token eingeben:");
        }

        for (int i = 0; i < rounds; i++) {
            int token = in.nextInt(); // wartet, bis ein Token ankommt

            // Ausgabe über System.err,
            System.err.println("Node " + id + ": Token " + token);
            Thread.sleep(500);

            token++;
            System.out.println(token);
        }
    }
}
