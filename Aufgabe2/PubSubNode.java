import java.io.IOException;
import java.nio.ByteBuffer;

import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PubSubNode {
    private static final String LOKAL = "tcp://127.0.0.1";
    private static final String PROBE = "bereit";
    static final int EMPFANGS_TIMEOUT = 30_000;

    public static void main(String[] args) throws IOException {
        int id = Integer.parseInt(args[0]);
        int durchlaeufe = Integer.parseInt(args[1]);
        int vorgaenger = Integer.parseInt(args[2]);
        boolean erster = id == 1;
        byte[] eigenesTopic = topic(id);

        try (ZContext kontext = new ZContext()) {
            kontext.setLinger(5000);
            ZMQ.Socket pub = kontext.createSocket(SocketType.PUB);
            ZMQ.Socket sub = kontext.createSocket(SocketType.SUB);
            String starttoken = null;
            try (ZMQ.Socket steuerung = kontext.createSocket(SocketType.PAIR)) {
                steuerung.setReceiveTimeOut(EMPFANGS_TIMEOUT);
                steuerung.connect(args[3]);
                steuerung.send(binden(pub));
                if (durchlaeufe == 0) {
                    return;
                }

                sub.subscribe(topic(vorgaenger));
                sub.connect(empfangen(steuerung));
                if (erster) {
                    starttoken = empfangen(steuerung);
                }
            }

            if (erster) {
                warteAufRing(pub, sub, eigenesTopic);
            }
            sub.setReceiveTimeOut(EMPFANGS_TIMEOUT);

            for (int i = 0; i < durchlaeufe; i++) {
                String nachricht = erster && i == 0 ? starttoken : tokenEmpfangen(pub, sub, eigenesTopic, erster);
                int token = Integer.parseInt(nachricht);
                System.err.println("Node " + id + ": Token " + token);
                senden(pub, eigenesTopic, Integer.toString(token + 1));
            }

            if (erster) {
                tokenEmpfangen(pub, sub, eigenesTopic, true);
            }
        }
    }

    private static void warteAufRing(ZMQ.Socket pub, ZMQ.Socket sub, byte[] topic) throws IOException {
        // Eine zurückgekehrte Probe bestätigt, dass alle Abos im Ring aktiv sind.
        int probeIntervall = 50;
        sub.setReceiveTimeOut(probeIntervall);
        for (int i = 0; i < EMPFANGS_TIMEOUT / probeIntervall; i++) {
            senden(pub, topic, PROBE);
            if (sub.recv() != null && PROBE.equals(empfangen(sub))) {
                return;
            }
        }
        throw new IOException("Der PUB/SUB-Ring wurde nicht rechtzeitig bereit.");
    }

    private static String tokenEmpfangen(ZMQ.Socket pub, ZMQ.Socket sub, byte[] topic, boolean erster)
            throws IOException {
        while (true) {
            if (sub.recv() == null) {
                throw new IOException("Kein Topic empfangen.");
            }
            String nachricht = empfangen(sub);
            if (!PROBE.equals(nachricht)) {
                return nachricht;
            }
            if (!erster) {
                senden(pub, topic, PROBE);
            }
        }
    }

    private static byte[] topic(int id) {
        return ByteBuffer.allocate(Integer.BYTES).putInt(id).array();
    }

    private static void senden(ZMQ.Socket pub, byte[] topic, String nachricht) {
        pub.sendMore(topic);
        pub.send(nachricht);
    }

    static String binden(ZMQ.Socket socket) {
        return LOKAL + ":" + socket.bindToRandomPort(LOKAL);
    }

    static String empfangen(ZMQ.Socket socket) throws IOException {
        String nachricht = socket.recvStr();
        if (nachricht == null) {
            throw new IOException("Keine ZeroMQ-Nachricht empfangen.");
        }
        return nachricht;
    }
}
