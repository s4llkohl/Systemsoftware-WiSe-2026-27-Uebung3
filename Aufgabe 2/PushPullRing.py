
import multiprocessing
import zmq
import time

from PushPullNode import push_pull_node


def push_pull_ring():

    number_of_nodes = 4
    max_rounds = 10

    base_port = 5551

    processes = []

    ports = [
        base_port + i
        for i in range(number_of_nodes)
    ]

    for i in range(number_of_nodes):

        node_id = i + 1

        own_port = ports[i]

        next_port = ports[
            (i + 1) % number_of_nodes
        ]

        p = multiprocessing.Process(target=push_pull_node, args=(node_id, own_port, next_port, max_rounds))

        processes.append(p)
        p.start()

    context = zmq.Context()
    start_socket = context.socket(zmq.PUSH)

    start_socket.connect(
        f"tcp://127.0.0.1:{ports[0]}"
    )

    start_socket.send_pyobj(0)

    start_socket.close()
    context.term()

    for p in processes:
        p.join()

    print("Ende")


if __name__ == "__main__":
    push_pull_ring()
