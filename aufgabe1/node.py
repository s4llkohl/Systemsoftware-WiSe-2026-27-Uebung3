"""Aufgabe 1b: Node liest Token aus stdin (Pipe), gibt ihn aus, erhoeht ihn und schreibt ihn auf stdout (Pipe).

Aufruf: python node.py <id> <durchlaeufe> [sleep]
Log-Ausgaben gehen auf stderr, damit stdout nur den Token-Kanal bildet.
"""
import sys
import time


def main():
    node_id, rounds = int(sys.argv[1]), int(sys.argv[2])
    delay = float(sys.argv[3]) if len(sys.argv) > 3 else 0.0
    for _ in range(rounds):
        line = sys.stdin.readline()          # 1. Token aus Eingabe-Pipe empfangen
        if not line:                         # EOF: Vorgaenger ist weg
            break
        token = int(line)
        print(f"Node {node_id}: Token {token}", file=sys.stderr, flush=True)  # 2. ausgeben
        time.sleep(delay)
        token += 1                           # 3. erhoehen
        sys.stdout.write(f"{token}\n")       # 4. an Nachfolger weitergeben
        sys.stdout.flush()
    # 5. Ende nach maximaler Anzahl Durchlaeufe


if __name__ == "__main__":
    main()
