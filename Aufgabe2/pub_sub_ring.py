
import multiprocessing
import time
import zmq

from pub_sub_node import pub_sub_node


def main():

    number_of_nodes = 4
    max_rounds = 5

    base_port = 6000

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

    #Alle Nodes starten
    for i in range(number_of_nodes):

        successor = (i + 1) % number_of_nodes

        process = ctx.Process(
            target=pub_sub_node,
            args=(
                i,
                ports[i],
                ports[successor],
                max_rounds,
                ready_events[i],
                number_of_nodes
            ),
            name=f"PubSubNode-{i}"
        )

        processes.append(process)
        process.start()

    for event in ready_events:
        event.wait()

    time.sleep(1)

    #Initialen Token veröffentlichen
    context = zmq.Context()

    initial_publisher = context.socket(zmq.PUB)

    initial_publisher.connect(
        f"tcp://127.0.0.1:{ports[0]}"
    )

    time.sleep(1)

    initial_publisher.send_multipart([
        str(number_of_nodes - 1).encode(),
        b"0"
    ])

    print("Initialer Token 0 wurde veröffentlicht.")

    time.sleep(0.5)

    initial_publisher.close()
    context.term()

    for process in processes:
        process.join()

    print("PubSubRing beendet.")


if __name__ == "__main__":
    main()
