
import multiprocessing as mp
import zmq
import uuid
import json
import time


class PubSubNode(mp.Process):

    def __init__(self, node_id, predecessor_port, own_port,
                 max_steps, ready, start_event=None):

        super().__init__()

        self.node_id = node_id
        self.predecessor_port = predecessor_port
        self.own_port = own_port
        self.max_steps = max_steps
        self.ready = ready
        self.start_event = start_event

    def run(self):

        # ZeroMQ-Kontext erstellen
        context = zmq.Context()

        # PUB-Socket zum Veröffentlichen
        pub_socket = context.socket(zmq.PUB)
        pub_socket.setsockopt(zmq.LINGER, 1000)
        pub_socket.bind(f"tcp://127.0.0.1:{self.own_port}")

        # SUB-Socket zum Empfangen
        sub_socket = context.socket(zmq.SUB)
        sub_socket.setsockopt(zmq.LINGER, 1000)

        sub_socket.connect(
            f"tcp://127.0.0.1:{self.predecessor_port}"
        )

        # Ausschließlich Nachrichten des Vorgängers abonnieren
        sub_socket.setsockopt(
            zmq.SUBSCRIBE,
            self.predecessor_id.encode()
        ) if hasattr(self, "predecessor_id") else None

        # Signalisieren, dass die Sockets eingerichtet sind
        self.ready.set()

        # Der letzte Node startet den Tokenring
        if self.start_event is not None:

            self.start_event.wait()

            message = {
                "token": 0,
                "stop": False,
                "origin": None
            }

            pub_socket.send_multipart([
                self.node_id.encode(),
                json.dumps(message).encode()
            ])

        while True:

            # 1. Nachricht empfangen
            topic, payload = sub_socket.recv_multipart()

            message = json.loads(payload.decode())

            # Beendigungssignal empfangen
            if message["stop"]:

                # Beendigungssignal hat den gesamten Ring durchlaufen
                if message["origin"] == self.node_id:
                    break

                print(
                    f"Node {self.node_id}: Beendigungssignal empfangen.",
                    flush=True
                )

                # Beendigungssignal weiterleiten
                pub_socket.send_multipart([
                    self.node_id.encode(),
                    payload
                ])

                time.sleep(0.1)
                break

            # 2. Token und eigene ID ausgeben
            token = message["token"]

            print(
                f"Node {self.node_id}: Token = {token}",
                flush=True
            )

            # 3. Token erhöhen
            token += 1

            time.sleep(0.2)

            # 4. Maximale Anzahl erreicht?
            if token >= self.max_steps:

                print(
                    f"Node {self.node_id}: Maximum erreicht.",
                    flush=True
                )

                # Beendigungssignal erzeugen
                stop_message = {
                    "token": None,
                    "stop": True,
                    "origin": self.node_id
                }

                pub_socket.send_multipart([
                    self.node_id.encode(),
                    json.dumps(stop_message).encode()
                ])

                # Auf das zurückkehrende Signal warten
                continue

            # 5. Token unter eigener ID veröffentlichen
            next_message = {
                "token": token,
                "stop": False,
                "origin": None
            }

            pub_socket.send_multipart([
                self.node_id.encode(),
                json.dumps(next_message).encode()
            ])

        # Sockets und Kontext schließen
        sub_socket.close()
        pub_socket.close()
        context.term()


class PubSubRing:

    def __init__(self, num_nodes, max_rounds, base_port=5555):

        self.num_nodes = num_nodes
        self.max_rounds = max_rounds
        self.base_port = base_port

    def run(self):

        # Maximale Anzahl an Token-Verarbeitungen
        max_steps = self.num_nodes * self.max_rounds

        # Eindeutige IDs für alle Nodes erzeugen
        node_ids = [
            str(uuid.uuid4())
            for _ in range(self.num_nodes)
        ]

        # Ports für alle Nodes festlegen
        ports = [
            self.base_port + i
            for i in range(self.num_nodes)
        ]

        # Startsignal für den letzten Node
        start_event = mp.Event()

        # Bereitschaftssignale
        ready_events = [
            mp.Event()
            for _ in range(self.num_nodes)
        ]

        nodes = []

        # Nodes erzeugen
        for i in range(self.num_nodes):

            # Vorgänger bestimmen
            predecessor = (i - 1) % self.num_nodes

            # Node erzeugen
            node = PubSubNode(
                node_id=node_ids[i],
                predecessor_port=ports[predecessor],
                own_port=ports[i],
                max_steps=max_steps,
                ready=ready_events[i],
                start_event=start_event if i == self.num_nodes - 1 else None
            )

            # ID des Vorgängers für das Topic übergeben
            node.predecessor_id = node_ids[predecessor]

            nodes.append(node)

        # Alle Prozesse starten
        for node in nodes:
            node.start()

        # Warten, bis alle Nodes bereit sind
        for event in ready_events:

            if not event.wait(timeout=10):
                raise RuntimeError(
                    "Ein Node konnte nicht gestartet werden."
                )

        # Warten, bis sich alle SUB-Abonnements verbreitet haben
        time.sleep(1)

        # Initialen Token durch den letzten Node einspeisen
        start_event.set()

        # Auf alle Prozesse warten
        for node in nodes:
            node.join()

        print("Alle Nodes wurden beendet.", flush=True)


if __name__ == "__main__":

    NUM_NODES = 4
    MAX_ROUNDS = 10

    ring = PubSubRing(
        NUM_NODES,
        MAX_ROUNDS
    )

    ring.run()
