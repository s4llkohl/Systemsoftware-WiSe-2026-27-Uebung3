"""Aufgabe 2b: PubSubRing startet N PubSubNodes und veroeffentlicht den Start-Token.

Aufruf: python pub_sub_ring.py [anzahl_nodes=4] [durchlaeufe=5] [sleep=0.5] [basis_port=5555]
Der Ring publiziert den Start-Token unter dem Topic des Vorgaengers von Node 0 (n-1),
damit Node 0 ihn ueber sein normales Abo empfaengt.
"""
import subprocess
import sys
import time
from pathlib import Path

import zmq

NODE = Path(__file__).with_name("pub_sub_node.py")


def main():
    n = int(sys.argv[1]) if len(sys.argv) > 1 else 4
    rounds = int(sys.argv[2]) if len(sys.argv) > 2 else 5
    delay = sys.argv[3] if len(sys.argv) > 3 else "0.5"
    base = int(sys.argv[4]) if len(sys.argv) > 4 else 5555

    ctx = zmq.Context()
    pub = ctx.socket(zmq.PUB)
    pub.bind(f"tcp://127.0.0.1:{base + n}")

    procs = [
        subprocess.Popen([sys.executable, str(NODE), str(i), str(n), str(rounds), delay, str(base)])
        for i in range(n)
    ]

    # "Slow Joiner" - PUB verwirft Nachrichten ohne Abonnenten, daher kurz warten,
    # bis alle Nodes gestartet und verbunden sind. Robuster waere XPUB + Warten auf Abo-Nachricht.
    time.sleep(2)
    pub.send_string(f"{n - 1} 0")

    for p in procs:
        p.wait()
    pub.close()
    ctx.term()
    print("PubSubRing beendet")


if __name__ == "__main__":
    main()
