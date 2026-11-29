import java.io.IOException;

import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class PushPullNode {
    private static final String LOKAL = "tcp://127.0.0.1";
    static final int EMPFANGS_TIMEOUT = 30_000;

    public static void main(String[] args) throws IOException {
        String id = args[0];
        int durchlaeufe = Integer.parseInt(args[1]);
        String nachfolger = args[2];
        boolean erster = nachfolger.isEmpty();

        try (ZContext kontext = new ZContext()) {
            kontext.setLinger(5000);
            ZMQ.Socket empfang = kontext.createSocket(SocketType.PULL);
            String adresse = binden(empfang);
            try (ZMQ.Socket anmeldung = kontext.createSocket(SocketType.PUSH)) {
                anmeldung.connect(args[3]);
                anmeldung.send(adresse);
            }
            if (durchlaeufe == 0) {
                return;
            }

            empfang.setReceiveTimeOut(EMPFANGS_TIMEOUT);
            ZMQ.Socket ausgang = kontext.createSocket(SocketType.PUSH);
            ausgang.connect(erster ? empfangen(empfang) : nachfolger);

            for (int i = 0; i < durchlaeufe; i++) {
                int token = Integer.parseInt(empfangen(empfang));
                System.err.println("Node " + id + ": Token " + token);
                ausgang.send(Integer.toString(token + 1));
            }

            if (erster) {
                // Den letzten Token noch entgegennehmen, damit der letzte Node ihn zustellen kann.
                empfangen(empfang);
            }
        }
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
