
import time

def node(node_id, input_pipe, output_pipe, max_rounds):
    for i in range(max_rounds):

        token = input_pipe.recv()

        print(f"Node {node_id}: "f"Token empfangen = {token}",flush=True)

        token += 1
        time.sleep(0.1)

        output_pipe.send(token)

    print(f"Node {node_id} beendet sich.", flush=True)


    input_pipe.close()
    output_pipe.close()
