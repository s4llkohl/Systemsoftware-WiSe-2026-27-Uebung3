
import zmq
import time


def push_pull_node(node_id, own_port, next_port, max_rounds):

    context = zmq.Context()

    pull_socket = context.socket(zmq.PULL)
    pull_socket.bind(f"tcp://127.0.0.1:{own_port}")

    push_socket = context.socket(zmq.PUSH)
    push_socket.connect(f"tcp://127.0.0.1:{next_port}")

    print(f"Node {node_id} gestartet", flush=True)

    for i in range(max_rounds):

        token = pull_socket.recv_pyobj()

        print(f"Node {node_id}: Token = {token}", flush=True)

        token += 1

        push_socket.send_pyobj(token)

        time.sleep(0.5)

    print(f"Node {node_id} beendet.", flush=True)

    pull_socket.close()
    push_socket.close()
    context.term()
