
import time


def node_process(node_id, input_pipe, output_pipe,
                 max_rounds, initial_pipe=None):

    print(f"Node {node_id} gestartet", flush=True)

    for round_number in range(max_rounds):

        if node_id == 0 and round_number == 0:
            token = initial_pipe.recv()
        else:
            token = input_pipe.recv()

        print(
            f"Node {node_id}: "
            f"Durchlauf {round_number + 1}, "
            f"empfangener Token: {token}",
            flush=True
        )

        token += 1

        output_pipe.send(token)

        print(
            f"Node {node_id}: Token {token} weitergeleitet",
            flush=True
        )

        #Damit die Prozesse im Task-Manager sichtbar bleiben:
        time.sleep(0.8)

    print(f"Node {node_id} beendet", flush=True)

    input_pipe.close()
    output_pipe.close()

    if initial_pipe is not None:
        initial_pipe.close()
