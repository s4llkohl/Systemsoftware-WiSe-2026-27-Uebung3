
import zmq
import time


def pub_sub_node(node_id, own_port, successor_port,
                 max_rounds, ready_event, number_of_nodes):

    context = zmq.Context()

    pub_socket = context.socket(zmq.PUB)
    pub_socket.connect(
        f"tcp://127.0.0.1:{successor_port}"
    )

    sub_socket = context.socket(zmq.SUB)
    sub_socket.bind(
        f"tcp://127.0.0.1:{own_port}"
    )

    predecessor_id = (node_id - 1) % number_of_nodes

    sub_socket.setsockopt(
        zmq.SUBSCRIBE,
        str(predecessor_id).encode()
    )

    print(f"PubSubNode {node_id} gestartet", flush=True)

    ready_event.set()

    for round_number in range(max_rounds):

        # Nachricht empfangen
        topic, message = sub_socket.recv_multipart()

        token = int(message.decode())

        print(
            f"Node {node_id}: "
            f"Runde {round_number + 1}, "
            f"Token empfangen: {token}, "
            f"Topic: {topic.decode()}",
            flush=True
        )

        token += 1

        pub_socket.send_multipart([
            str(node_id).encode(),
            str(token).encode()
        ])

        print(
            f"Node {node_id}: Token {token} veröffentlicht",
            flush=True
        )

        time.sleep(0.3)

    print(f"PubSubNode {node_id} beendet", flush=True)

    # Nicht auf noch ausstehende Nachrichten warten
    pub_socket.close(linger=0)
    sub_socket.close(linger=0)

    context.term()
