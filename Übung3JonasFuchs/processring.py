import os
import sys
import json
import time
import argparse
import subprocess


def main():
    parser = argparse.ArgumentParser(
        description="Tokenring mit anonymen Linux-Pipes"
    )

    parser.add_argument("-n", "--nodes", type=int, default=4)
    parser.add_argument("-r", "--rounds", type=int, default=40)
    parser.add_argument("--delay", type=float, default=0.05)

    args = parser.parse_args()

    if args.nodes < 2 or args.rounds < 1:
        parser.error("Mindestens 2 Nodes und 1 Durchlauf erforderlich.")

    # Für jeden Node eine Pipe anlegen.
    pipes = [os.pipe() for _ in range(args.nodes)]

    processes = []

    node_script = os.path.join(
        os.path.dirname(os.path.abspath(__file__)),
        "node.py"
    )

    try:
        # Alle Node-Prozesse starten.
        for i in range(args.nodes):

            input_fd = pipes[i][0]
            output_fd = pipes[(i + 1) % args.nodes][1]

            process = subprocess.Popen(
                [
                    sys.executable,
                    node_script,
                    "--id", str(i),
                    "--in-fd", str(input_fd),
                    "--out-fd", str(output_fd),
                    "--rounds", str(args.rounds),
                    "--delay", str(args.delay)
                ],
                pass_fds=(input_fd, output_fd)
            )

            processes.append(process)

        # Der Elternprozess benötigt nur das Schreibende
        # der ersten Pipe.
        initial_write_fd = pipes[0][1]

        for read_fd, write_fd in pipes:
            os.close(read_fd)

            if write_fd != initial_write_fd:
                os.close(write_fd)

        # Initialen Token in Node 0 einspeisen.
        initial_token = {
            "token": 0,
            "hops": 0
        }

        data = (json.dumps(initial_token) + "\n").encode()
        os.write(initial_write_fd, data)

        os.close(initial_write_fd)

        # Auf alle Kindprozesse warten.
        for process in processes:
            process.wait()

        print("Tokenring erfolgreich beendet.")

    except KeyboardInterrupt:
        for process in processes:
            process.terminate()

        for process in processes:
            process.wait()


if __name__ == "__main__":
    main()
