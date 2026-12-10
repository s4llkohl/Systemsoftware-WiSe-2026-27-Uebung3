"""Aufgabe 2a: PushPullRing startet N PushPullNodes und speist den initialen Token per PUSH ein.

Aufruf: python push_pull_ring.py [anzahl_nodes=4] [durchlaeufe=5] [sleep=0.5] [basis_port=5555]
"""
import subprocess
import sys
from pathlib import Path

import zmq

NODE = Path(__file__).with_name("push_pull_node.py")


def main():
    n = int(sys.argv[1]) if len(sys.argv) > 1 else 4
    rounds = int(sys.argv[2]) if len(sys.argv) > 2 else 5
    delay = sys.argv[3] if len(sys.argv) > 3 else "0.5"
    base = int(sys.argv[4]) if len(sys.argv) > 4 else 5555

    procs = [
        subprocess.Popen([sys.executable, str(NODE), str(i), str(n), str(rounds), delay, str(base)])
        for i in range(n)
    ]

    ctx = zmq.Context()
    push = ctx.socket(zmq.PUSH)
    push.connect(f"tcp://127.0.0.1:{base}")  # PULL-Socket von Node 0
    push.send_string("0")                     # wird gepuffert, bis Node 0 gebunden hat
    push.close()                              # Standard-LINGER: wartet bis zugestellt
    ctx.term()

    for p in procs:
        p.wait()
    print("PushPullRing beendet")


if __name__ == "__main__":
    main()
