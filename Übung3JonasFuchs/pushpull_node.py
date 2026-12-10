import argparse
import json
import time
import zmq


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--id", type=int, required=True)
    p.add_argument("--nodes", type=int, required=True)
    p.add_argument("--base-port", type=int, default=5600)
    p.add_argument("--rounds", type=int, required=True)
    p.add_argument("--delay", type=float, default=0.05)
    a = p.parse_args()

    ctx = zmq.Context()
    pull = ctx.socket(zmq.PULL)
    push = ctx.socket(zmq.PUSH)
    pull.setsockopt(zmq.LINGER, 2000)
    push.setsockopt(zmq.LINGER, 2000)

    own = f"tcp://127.0.0.1:{a.base_port + a.id}"
    successor = f"tcp://127.0.0.1:{a.base_port + (a.id + 1) % a.nodes}"
    pull.bind(own)
    push.connect(successor)
    print(f"READY PushPullNode {a.id}", flush=True)

    try:
        while True:
            msg = json.loads(pull.recv().decode())
            if msg.get("stop"):
                push.send_json(msg)
                time.sleep(0.05)
                break

            msg["token"] += 1
            msg["hops"] += 1
            print(f"Node {a.id}: Token={msg['token']}, "
                  f"eigene ID={a.id}, Durchlauf={msg['hops']}", flush=True)
            time.sleep(a.delay)

            if msg["hops"] >= a.rounds:
                push.send_json({"stop": True})
                time.sleep(0.05)
                break
            push.send_json(msg)
    finally:
        pull.close()
        push.close()
        ctx.term()


if __name__ == "__main__":
    main()
