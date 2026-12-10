"""Aufgabe 2a: PushPullNode - PULL-Socket vom Vorgaenger, PUSH-Socket zum Nachfolger.

Aufruf: python push_pull_node.py <id> <anzahl_nodes> <durchlaeufe> [sleep] [basis_port]
Node i bindet PULL auf basis_port+i und verbindet PUSH mit basis_port+(i+1)%n.
"""
import sys
import time

import zmq


def main():
    node_id, n, rounds = int(sys.argv[1]), int(sys.argv[2]), int(sys.argv[3])
    delay = float(sys.argv[4]) if len(sys.argv) > 4 else 0.0
    base = int(sys.argv[5]) if len(sys.argv) > 5 else 5555

    ctx = zmq.Context()
    pull = ctx.socket(zmq.PULL)
    pull.bind(f"tcp://127.0.0.1:{base + node_id}")
    push = ctx.socket(zmq.PUSH)
    push.connect(f"tcp://127.0.0.1:{base + (node_id + 1) % n}")
    # Letzter Token des Rings hat keinen Empfaenger mehr -> max. 1 s warten, dann verwerfen
    push.setsockopt(zmq.LINGER, 1000)

    for _ in range(rounds):
        token = int(pull.recv_string())
        print(f"PushPullNode {node_id}: Token {token}", flush=True)
        time.sleep(delay)
        push.send_string(str(token + 1))

    pull.close()
    push.close()
    ctx.term()


if __name__ == "__main__":
    main()
