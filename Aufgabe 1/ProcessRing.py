

import multiprocessing

from Node import node


def process_ring():

    number_of_nodes = 4
    max_rounds = 10

    pipes = []

    for i in range(number_of_nodes):
        pipes.append(multiprocessing.Pipe())

    start_pipe = multiprocessing.Pipe()

    processes = []

    for i in range(number_of_nodes):

        if i == 0:
            input_pipe = start_pipe[0]
        else:
            input_pipe = pipes[i][0]

        if i == number_of_nodes - 1:
            output_pipe = start_pipe[1]
        else:
            output_pipe = pipes[i + 1][1]

        p = multiprocessing.Process(target=node, args=(i + 1, input_pipe, output_pipe, max_rounds))

        processes.append(p)

    for p in processes:
        p.start()

    for pipe in pipes:
        pipe[0].close()
        pipe[1].close()

    start_pipe[1].send(0)

    for p in processes:
        p.join()

    start_pipe[0].close()
    start_pipe[1].close()

    print("Tokenringende")


if __name__ == "__main__":
    process_ring()
