
import multiprocessing
import time
import zmq

from push_pull_node import push_pull_node


def main():

    number_of_nodes = 4
    max_rounds = 5

    base_port = 5555

    ports = [
        base_port + i
        for i in range(number_of_nodes)
    ]

    ctx = multiprocessing.get_context("spawn")

    ready_events = [
        ctx.Event()
        for _ in range(number_of_nodes)
    ]

    processes = []

    #Nodes starten
    for i in range(number_of_nodes):

        successor = (i + 1) % number_of_nodes

        process = ctx.Process(
            target=push_pull_node,
            args=(
                i,
                ports[i],
                ports[successor],
                max_rounds,
                ready_events[i]
            ),
            name=f"PushPullNode-{i}"
        )

        processes.append(process)
        process.start()

    for event in ready_events:
        event.wait()

    context = zmq.Context()
    initial_sender = context.socket(zmq.PUSH)

    initial_sender.connect(
        f"tcp://127.0.0.1:{ports[0]}"
    )

    time.sleep(1)

    initial_sender.send_pyobj(0)

    print("Initialer Token 0 wurde eingespeist.")

    initial_sender.close()
    context.term()

    for process in processes:
        process.join()

    print("PushPullRing beendet.")


if __name__ == "__main__":
    main()
