
import multiprocessing as mp
import uuid
import time


class Node(mp.Process):

    def __init__(self, incoming, outgoing, max_steps, initial=None):
        super().__init__()

        self.incoming = incoming
        self.outgoing = outgoing
        self.max_steps = max_steps
        self.initial = initial

    def run(self):

        # Eindeutige ID erzeugen
        node_id = uuid.uuid4()

        # Node 0 empfängt zuerst den initialen Token
        if self.initial is not None:
            token = self.initial.recv()
            self.initial.close()
        else:
            token = None

        while True:

            # Token empfangen, falls noch keiner vorhanden ist
            if token is None:
                token = self.incoming.recv()

            # Beendigungssignal empfangen
            if token is None:
                self.outgoing.send(None)
                break

            # 1. Token und eigene ID ausgeben
            print(f"Node {node_id}: Token = {token}", flush=True)

            # 2. Token erhöhen
            token += 1

            # Verzögerung zur Beobachtung im Task-Manager
            time.sleep(0.2)

            # 3. Maximale Anzahl erreicht?
            if token >= self.max_steps:

                print(
                    f"Node {node_id}: Maximum erreicht.",
                    flush=True
                )

                # Beendigungssignal in den Ring geben
                self.outgoing.send(None)

                # Warten, bis das Signal einmal den Ring
                # vollständig durchlaufen hat
                self.incoming.recv()

                break

            # 4. Token an nächsten Prozess weitergeben
            self.outgoing.send(token)

            # Für den nächsten Durchlauf wieder empfangen
            token = None

        self.incoming.close()
        self.outgoing.close()


class ProcessRing:

    def __init__(self, num_nodes, max_rounds):

        self.num_nodes = num_nodes
        self.max_rounds = max_rounds

    def run(self):

        # Maximale Anzahl der Token-Verarbeitungen
        max_steps = self.num_nodes * self.max_rounds

        # Pipes zwischen den Nodes erstellen
        pipes = [
            mp.Pipe(duplex=False)
            for _ in range(self.num_nodes)
        ]

        # Separate Pipe für den initialen Token
        initial_recv, initial_send = mp.Pipe(duplex=False)

        nodes = []

        # Nodes erzeugen und Pipes zuweisen
        for i in range(self.num_nodes):

            # Eingabe-Pipe vom vorherigen Node
            incoming = pipes[(i - 1) % self.num_nodes][0]

            # Ausgabe-Pipe zum nächsten Node
            outgoing = pipes[i][1]

            # Nur Node 0 erhält die initiale Pipe
            initial = initial_recv if i == 0 else None

            node = Node(
                incoming,
                outgoing,
                max_steps,
                initial
            )

            nodes.append(node)

        # Alle Prozesse starten
        for node in nodes:
            node.start()

        # Initialen Token einspeisen
        initial_send.send(0)
        initial_send.close()

        # Pipe-Enden des Hauptprozesses schließen
        initial_recv.close()

        for read_end, write_end in pipes:
            read_end.close()
            write_end.close()

        # Auf alle Prozesse warten
        for node in nodes:
            node.join()

        print("Alle Nodes wurden beendet.", flush=True)


if __name__ == "__main__":

    NUM_NODES = 4
    MAX_ROUNDS = 10

    ring = ProcessRing(
        NUM_NODES,
        MAX_ROUNDS
    )

    ring.run()
