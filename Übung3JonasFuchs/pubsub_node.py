import argparse
import json
import time
import zmq


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--id", type=int, required=True)
    p.add_argument("--nodes", type=int, required=True)
    p.add_argument("--base-port", type=int, default=5700)
    p.add_argument("--rounds", type=int, required=True)
    p.add_argument("--delay", type=float, default=0.05)
    a = p.parse_args()

    ctx = zmq.Context()
    pub = ctx.socket(zmq.PUB)
    sub = ctx.socket(zmq.SUB)
    pub.setsockopt(zmq.LINGER, 2000)
    sub.setsockopt(zmq.LINGER, 2000)

    own = f"tcp://127.0.0.1:{a.base_port + a.id}"
    predecessor = (a.id - 1) % a.nodes
    predecessor_endpoint = f"tcp://127.0.0.1:{a.base_port + predecessor}"
    pub.bind(own)
    sub.connect(predecessor_endpoint)
    # Der Starter speist den ersten Token als logische Veröffentlichung des
    # letzten Nodes ein. Node 0 verbindet sich deshalb zusätzlich mit diesem
    # Publisher, bleibt aber auf dasselbe Vorgänger-Topic beschränkt.
    if a.id == 0:
        sub.connect(f"tcp://127.0.0.1:{a.base_port + a.nodes}")
    sub.setsockopt(zmq.SUBSCRIBE, f"{predecessor}:".encode())
    print(f"READY PubSubNode {a.id}, abonniert Topic {predecessor}", flush=True)

    try:
        while True:
            topic, payload = sub.recv_multipart()
            msg = json.loads(payload.decode())
            if msg.get("stop"):
                pub.send_multipart([f"{a.id}:".encode(), json.dumps(msg).encode()])
                time.sleep(0.1)
                break

            msg["token"] += 1
            msg["hops"] += 1
            print(f"Node {a.id}: Token={msg['token']}, "
                  f"eigene ID={a.id}, Durchlauf={msg['hops']}", flush=True)
            time.sleep(a.delay)

            outgoing = {"stop": True} if msg["hops"] >= a.rounds else msg
            pub.send_multipart([f"{a.id}:".encode(),
                                json.dumps(outgoing).encode()])
            if outgoing.get("stop"):
                time.sleep(0.1)
                break
    finally:
        sub.close()
        pub.close()
        ctx.term()


if __name__ == "__main__":
    main()
