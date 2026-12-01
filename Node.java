package org.example;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;

public class Node {
    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: java Node <id> <maxRounds> [sleepMs]");
            System.exit(1);
        }

        int id = Integer.parseInt(args[0]);
        int maxRounds = Integer.parseInt(args[1]);
        long sleepMs = args.length >= 3 ? Long.parseLong(args[2]) : 0L;

        try (
                BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
                BufferedWriter out = new BufferedWriter(new OutputStreamWriter(System.out))
        ) {
            while (true) {
                // 1. Token über Pipe empfangen
                String line = in.readLine();
                if (line == null) {
                    break;
                }

                int token = Integer.parseInt(line.trim());

                // 2. Empfangenen Token und eigene ID ausgeben
                System.err.printf("[Pipe-Node %d] Empfangen: Token = %d%n", id, token);

                if (sleepMs > 0) {
                    Thread.sleep(sleepMs);
                }

                // 5. Beenden, sobald maximale Anzahl an Durchläufen erreicht ist
                if (token >= maxRounds) {
                    System.err.printf("[Pipe-Node %d] Maximale Anzahl (%d) erreicht. Beende.%n", id, maxRounds);
                    break;
                }

                // 3. Token um eins erhöhen
                int nextToken = token + 1;

                // 4. Token über weitere Pipe an den nächsten Prozess weitergeben
                out.write(Integer.toString(nextToken));
                out.newLine();
                out.flush();
            }
        } catch (IOException | InterruptedException e) {
            System.err.printf("[Pipe-Node %d] Fehler: %s%n", id, e.getMessage());
            Thread.currentThread().interrupt();
        }
    }
}
