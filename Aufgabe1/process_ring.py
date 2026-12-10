
import multiprocessing
from node import node_process


def main():

    number_of_nodes = 4
    max_rounds = 5

    ctx = multiprocessing.get_context("spawn")

    pipes = [
        ctx.Pipe(duplex=False)
        for _ in range(number_of_nodes)
    ]

    # Separate Pipe für den initialen Token
    initial_recv, initial_send = ctx.Pipe(duplex=False)

    processes = []

    #Prozesse erzeugen
    for i in range(number_of_nodes):

        input_pipe = pipes[(i - 1) % number_of_nodes][0]

        output_pipe = pipes[i][1]

        initial_pipe = initial_recv if i == 0 else None

        process = ctx.Process(
            target=node_process,
            args=(
                i,
                input_pipe,
                output_pipe,
                max_rounds,
                initial_pipe
            ),
            name=f"Node-{i}"
        )

        processes.append(process)

    for process in processes:
        process.start()

    initial_send.send(0)
    initial_send.close()

    for i in range(number_of_nodes):
        pipes[i][1].close()

        if i != number_of_nodes - 1:
            pipes[i][0].close()

    initial_recv.close()

    for process in processes:
        process.join()

    final_token = pipes[number_of_nodes - 1][0].recv()

    pipes[number_of_nodes - 1][0].close()

    print("\nAlle Prozesse beendet.")
    print(f"Finaler Token: {final_token}")


if __name__ == "__main__":
    main()
