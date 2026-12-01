package org.example;

import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PubSubNode {
    private static final String STOP_MESSAGE = "STOP";

    public static void main(String[] args) {
        if (args.length < 7) {
            System.err.println("Usage: java org.example.PubSubNode <id> <prevId> <pubPort> <prevPubPort> <maxRounds> <sleepMs> <isSeed>");
            System.exit(1);
        }

        int id = Integer.parseInt(args[0]);
        int prevId = Integer.parseInt(args[1]);
        int pubPort = Integer.parseInt(args[2]);
        int prevPubPort = Integer.parseInt(args[3]);
        int maxRounds = Integer.parseInt(args[4]);
        long sleepMs = Long.parseLong(args[5]);
        boolean isSeed = Boolean.parseBoolean(args[6]);

        String ownTopic = Integer.toString(id);
        String prevTopic = Integer.toString(prevId);

        try (ZContext context = new ZContext()) {
            ZMQ.Socket pubSocket = context.createSocket(SocketType.PUB);
            ZMQ.Socket subSocket = context.createSocket(SocketType.SUB);

            subSocket.setReceiveTimeOut(200);

            pubSocket.bind("tcp://127.0.0.1:" + pubPort);
            subSocket.connect("tcp://127.0.0.1:" + prevPubPort);
            subSocket.subscribe(prevTopic.getBytes(ZMQ.CHARSET));

            Thread.sleep(600);

            if (isSeed) {
                int initialToken = 0;
                System.out.printf("[PUB/SUB Node %d] Starte Ring mit Token = %d (Topic '%s')%n",
                        id, initialToken, ownTopic);
                if (sleepMs > 0) {
                    Thread.sleep(sleepMs);
                }
                pubSocket.sendMore(ownTopic);
                pubSocket.send(Integer.toString(initialToken + 1), 0);
            }

            while (!Thread.currentThread().isInterrupted()) {
                String topic = subSocket.recvStr(0);
                if (topic == null) {
                    continue;
                }

                String payload = subSocket.hasReceiveMore()
                        ? subSocket.recvStr(0)
                        : "";

                String trimmed = payload.trim();
                if (STOP_MESSAGE.equals(trimmed)) {
                    pubSocket.sendMore(ownTopic);
                    pubSocket.send(STOP_MESSAGE, 0);
                    System.out.printf("[PUB/SUB Node %d] STOP erhalten. Beende.%n", id);
                    break;
                }

                int token = Integer.parseInt(trimmed);
                System.out.printf("[PUB/SUB Node %d] (von Topic '%s') Empfangen: Token = %d%n",
                        id, topic, token);

                if (sleepMs > 0) {
                    Thread.sleep(sleepMs);
                }

                if (token >= maxRounds) {
                    System.out.printf("[PUB/SUB Node %d] Maximale Anzahl (%d) erreicht. Sende STOP.%n",
                            id, maxRounds);
                    pubSocket.sendMore(ownTopic);
                    pubSocket.send(STOP_MESSAGE, 0);
                    break;
                }

                int nextToken = token + 1;
                pubSocket.sendMore(ownTopic);
                pubSocket.send(Integer.toString(nextToken), 0);
            }

            Thread.sleep(150);
            subSocket.close();
            pubSocket.close();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}