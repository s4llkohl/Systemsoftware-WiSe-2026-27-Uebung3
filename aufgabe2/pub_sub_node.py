"""Aufgabe 2b: PubSubNode - PUB mit eigener ID als Topic, SUB nur auf Topic des direkten Vorgaengers.

Aufruf: python pub_sub_node.py <id> <anzahl_nodes> <durchlaeufe> [sleep] [basis_port]
Node i bindet PUB auf basis_port+i. SUB verbindet sich mit dem PUB des Vorgaengers (basis_port+(i-1)%n);
Node 0 zusaetzlich mit dem PUB des Ring-Prozesses (basis_port+n), ueber den der Start-Token kommt.
Nachricht: "<topic> <token>", Abo auf "<vorgaenger_id> " (Leerzeichen verhindert, dass "1" auch "10" matcht).
"""
import sys
import time

import zmq


def main():
    node_id, n, rounds = int(sys.argv[1]), int(sys.argv[2]), int(sys.argv[3])
    delay = float(sys.argv[4]) if len(sys.argv) > 4 else 0.0
    base = int(sys.argv[5]) if len(sys.argv) > 5 else 5555
    prev = (node_id - 1) % n

    ctx = zmq.Context()
    pub = ctx.socket(zmq.PUB)
    pub.bind(f"tcp://127.0.0.1:{base + node_id}")
    sub = ctx.socket(zmq.SUB)
    sub.connect(f"tcp://127.0.0.1:{base + prev}")
    if node_id == 0:
        sub.connect(f"tcp://127.0.0.1:{base + n}")  # Einspeisung durch den Ring-Prozess
    sub.setsockopt_string(zmq.SUBSCRIBE, f"{prev} ")

    for _ in range(rounds):
        _topic, token = sub.recv_string().split()
        token = int(token)
        print(f"PubSubNode {node_id}: Token {token}", flush=True)
        time.sleep(delay)
        pub.send_string(f"{node_id} {token + 1}")

    pub.setsockopt(zmq.LINGER, 1000)
    pub.close()
    sub.close()
    ctx.term()


if __name__ == "__main__":
    main()
