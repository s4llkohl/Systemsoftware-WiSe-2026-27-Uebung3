
import argparse
import json
import os
import signal
import time


def read_message(fd):

    data = bytearray()
    while True:
        chunk = os.read(fd, 1)
        if not chunk:
            if not data:
                return None
            raise EOFError("Pipe wurde mitten in einer Nachricht geschlossen")
        if chunk == b"\n":
            return json.loads(data.decode("utf-8"))
        data.extend(chunk)


def write_message(fd, message):
    payload = (json.dumps(message) + "\n").encode("utf-8")
    # Kleine Nachricht: Ein einzelner write-Aufruf vermeidet Interleaving.
    os.write(fd, payload)


def node(node_id, read_fd, write_fd, all_fds, max_hops, delay):
    for fd in all_fds:
        if fd not in (read_fd, write_fd):
            try:
                os.close(fd)
            except OSError:
                pass

    try:
        while True:
            message = read_message(read_fd)
            if message is None:
                return
            if message.get("stop"):
                write_message(write_fd, message)
                return

            message["token"] += 1
            message["hops"] += 1
            print(f"Node {node_id}: Token={message['token']}, "
                  f"eigene ID={node_id}, Durchlauf={message['hops']}",
                  flush=True)
            time.sleep(delay)

            if message["hops"] >= max_hops:
                write_message(write_fd, {"stop": True})
                return
            write_message(write_fd, message)
    finally:
        os.close(read_fd)
        os.close(write_fd)


def main():
    parser = argparse.ArgumentParser(description="Tokenring mit anonymen Pipes")
    parser.add_argument("-n", "--nodes", type=int, default=4)
    parser.add_argument("-r", "--rounds", type=int, default=40,
                        help="Anzahl der gesamten Token-Übergaben")
    parser.add_argument("--delay", type=float, default=0.05)
    args = parser.parse_args()

    if args.nodes < 2 or args.rounds < 1 or args.delay < 0:
        parser.error("nodes >= 2, rounds >= 1 und delay >= 0 erforderlich")

    pipes = [os.pipe() for _ in range(args.nodes)]
    all_fds = [fd for pair in pipes for fd in pair]
    children = []

    for i in range(args.nodes):
        pid = os.fork()
        if pid == 0:
            # Knoten i liest aus Pipe i und schreibt in die Pipe seines Nachfolgers.
            read_fd = pipes[i][0]
            write_fd = pipes[(i + 1) % args.nodes][1]
            node(i, read_fd, write_fd, all_fds, args.rounds, args.delay)
            os._exit(0)
        children.append(pid)

    # Der Elternprozess benötigt nur das Schreibende der ersten Pipe.
    seed_fd = pipes[0][1]
    for fd in all_fds:
        if fd != seed_fd:
            os.close(fd)

    write_message(seed_fd, {"token": 0, "hops": 0})
    os.close(seed_fd)

    failed = False
    for pid in children:
        _, status = os.waitpid(pid, 0)
        if not os.WIFEXITED(status) or os.WEXITSTATUS(status) != 0:
            failed = True
    if failed:
        raise SystemExit("Mindestens ein Node-Prozess ist fehlgeschlagen")


if __name__ == "__main__":
    main()
