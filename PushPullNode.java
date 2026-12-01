package org.example;

import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullNode {
    private static final String STOP_MESSAGE = "STOP";

    public static void main(String[] args) {
        if (args.length < 4) {
            System.err.println("Usage: java org.example.PushPullNode <id> <pullPort> <nextPushPort> <maxRounds> [sleepMs]");
            System.exit(1);
        }

        int id = Integer.parseInt(args[0]);
        int pullPort = Integer.parseInt(args[1]);
        int nextPushPort = Integer.parseInt(args[2]);
        int maxRounds = Integer.parseInt(args[3]);
        long sleepMs = args.length >= 5 ? Long.parseLong(args[4]) : 0L;

        try (ZContext context = new ZContext()) {

            ZMQ.Socket pullSocket = context.createSocket(SocketType.PULL);
            ZMQ.Socket pushSocket = context.createSocket(SocketType.PUSH);

            pullSocket.setReceiveTimeOut(200);
            pushSocket.setSendTimeOut(200);

            pullSocket.bind("tcp://127.0.0.1:" + pullPort);
            pushSocket.connect("tcp://127.0.0.1:" + nextPushPort);

            while (!Thread.currentThread().isInterrupted()) {
                String received = pullSocket.recvStr(0);
                if (received == null) {
                    continue;
                }

                String trimmed = received.trim();
                if (STOP_MESSAGE.equals(trimmed)) {
                    pushSocket.send(STOP_MESSAGE, 0);
                    System.out.printf("[PUSH/PULL Node %d] STOP erhalten. Beende.%n", id);
                    break;
                }

                int token = Integer.parseInt(trimmed);
                System.out.printf("[PUSH/PULL Node %d] Empfangen: Token = %d%n", id, token);

                if (sleepMs > 0) {
                    Thread.sleep(sleepMs);
                }

                if (token >= maxRounds) {
                    System.out.printf("[PUSH/PULL Node %d] Maximale Anzahl (%d) erreicht. Sende STOP.%n", id, maxRounds);
                    pushSocket.send(STOP_MESSAGE, 0);
                    break;
                }

                int nextToken = token + 1;
                pushSocket.send(Integer.toString(nextToken), 0);
            }

            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}