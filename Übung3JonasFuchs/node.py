
import os
import json
import argparse
import time


def read_message(fd):
    data = bytearray()

    while True:
        char = os.read(fd, 1)

        if not char:
            return None

        if char == b"\n":
            return json.loads(data.decode())

        data.extend(char)


def write_message(fd, message):
    data = (json.dumps(message) + "\n").encode()

    while data:
        written = os.write(fd, data)
        data = data[written:]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--id", type=int, required=True)
    parser.add_argument("--in-fd", type=int, required=True)
    parser.add_argument("--out-fd", type=int, required=True)
    parser.add_argument("--rounds", type=int, required=True)
    parser.add_argument("--delay", type=float, default=0.05)

    args = parser.parse_args()

    try:
        while True:
            message = read_message(args.in_fd)

            if message is None:
                break

            if message.get("stop"):
                write_message(args.out_fd, message)
                break

            message["token"] += 1
            message["hops"] += 1

            print(
                f"Node {args.id}: "
                f"Token={message['token']}, "
                f"ID={args.id}, "
                f"Durchlauf={message['hops']}",
                flush=True
            )

            time.sleep(args.delay)

            if message["hops"] >= args.rounds:
                write_message(args.out_fd, {"stop": True})

                # Auf das Stop-Paket warten, das einmal
                # durch den gesamten Ring gelaufen ist.
                read_message(args.in_fd)
                break

            write_message(args.out_fd, message)

    finally:
        os.close(args.in_fd)
        os.close(args.out_fd)


if __name__ == "__main__":
    main()
