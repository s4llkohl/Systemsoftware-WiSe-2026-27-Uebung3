
import zmq
import time


def push_pull_node(node_id, own_port, successor_port,
                   max_rounds, ready_event):

    context = zmq.Context()

    pull_socket = context.socket(zmq.PULL)
    pull_socket.bind(f"tcp://127.0.0.1:{own_port}")

    push_socket = context.socket(zmq.PUSH)
    push_socket.connect(f"tcp://127.0.0.1:{successor_port}")

    print(f"PushPullNode {node_id} gestartet", flush=True)

    ready_event.set()

    for round_number in range(max_rounds):

        token = pull_socket.recv_pyobj()

        print(
            f"Node {node_id}: "
            f"Runde {round_number + 1}, Token: {token}",
            flush=True
        )

        token += 1

        push_socket.send_pyobj(token)

        print(
            f"Node {node_id}: Token {token} gesendet",
            flush=True
        )

        time.sleep(0.3)

    print(f"Node {node_id} beendet", flush=True)

    pull_socket.close()
    push_socket.close()
    context.term()
