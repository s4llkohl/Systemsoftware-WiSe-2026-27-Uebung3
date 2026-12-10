
import argparse
import subprocess
import sys
import time
import zmq


def main():
    p = argparse.ArgumentParser()
    p.add_argument("-n", "--nodes", type=int, default=4)
    p.add_argument("-r", "--rounds", type=int, default=40)
    p.add_argument("--base-port", type=int, default=5700)
    p.add_argument("--delay", type=float, default=0.05)
    a = p.parse_args()
    if a.nodes < 2 or a.rounds < 1:
        p.error("nodes >= 2 und rounds >= 1 erforderlich")

    script = __file__.replace("pubsub_ring.py", "pubsub_node.py")
    children = []
    try:
        for i in range(a.nodes):
            children.append(subprocess.Popen([
                sys.executable, script, "--id", str(i),
                "--nodes", str(a.nodes), "--base-port", str(a.base_port),
                "--rounds", str(a.rounds), "--delay", str(a.delay)
            ]))

        # PUB/SUB ist asynchron. Die Wartezeit verhindert den Slow-Joiner-
        # Effekt, bei dem eine frühe Veröffentlichung verloren gehen könnte.
        time.sleep(2.0)

        ctx = zmq.Context()
        seed = ctx.socket(zmq.PUB)
        seed.setsockopt(zmq.LINGER, 2000)
        seed.bind(f"tcp://127.0.0.1:{a.base_port + a.nodes}")
        # Node 0 abonniert ausschließlich das Topic des letzten Nodes.
        # Der Starter veröffentlicht den Start-Token mit genau diesem Topic.
        last_topic = f"{a.nodes - 1}:".encode()
        seed.send_multipart([last_topic,
                             b'{"token":0,"hops":0}'])
        time.sleep(0.5)
        seed.close()
        ctx.term()

        codes = [proc.wait() for proc in children]
        if any(codes):
            raise SystemExit(f"Node-Prozess mit Exitcode fehlgeschlagen: {codes}")
    except KeyboardInterrupt:
        for proc in children:
            proc.terminate()
        for proc in children:
            proc.wait()


if __name__ == "__main__":
    main()
