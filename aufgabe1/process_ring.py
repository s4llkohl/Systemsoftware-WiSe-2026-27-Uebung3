"""Aufgabe 1c: ProcessRing verbindet N Node-Prozesse ueber anonyme Pipes zu einem Ring.

Aufruf: python process_ring.py [anzahl_nodes=4] [durchlaeufe=5] [sleep=0.5]
Node i liest aus pipe[i] und schreibt in pipe[(i+1) % n]; der letzte schreibt also in die Pipe des ersten.
"""
import os
import subprocess
import sys
from pathlib import Path

NODE = Path(__file__).with_name("node.py")


def main():
    n = int(sys.argv[1]) if len(sys.argv) > 1 else 4
    rounds = int(sys.argv[2]) if len(sys.argv) > 2 else 5
    delay = sys.argv[3] if len(sys.argv) > 3 else "0.5"

    pipes = [os.pipe() for _ in range(n)]  # pipes[i] = (read, write) = Eingabe von Node i
    procs = [
        subprocess.Popen(
            [sys.executable, str(NODE), str(i), str(rounds), delay],
            stdin=pipes[i][0],               # Eingabe-Pipe
            stdout=pipes[(i + 1) % n][1],    # Ausgabe-Pipe = Eingabe des Nachfolgers
        )
        for i in range(n)
    ]

    # Kinder haben ihre Enden geerbt; Ring-Prozess schliesst alles ausser Einspeisung (pipes[0])
    for i, (r, w) in enumerate(pipes):
        if i != 0:
            os.close(r)
            os.close(w)

    os.write(pipes[0][1], b"0\n")  # initialen Token in den ersten Prozess einspeisen
    os.close(pipes[0][1])

    for p in procs:
        p.wait()

    # Letzter Token des letzten Nodes landet in pipes[0]; Ring haelt das Leseende offen (kein EPIPE)
    with os.fdopen(pipes[0][0]) as f:
        print(f"Ring beendet, End-Token: {f.read().strip()} (erwartet {n * rounds})")


if __name__ == "__main__":
    main()
