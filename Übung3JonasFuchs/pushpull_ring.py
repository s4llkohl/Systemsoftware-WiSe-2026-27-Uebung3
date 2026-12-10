import argparse
import subprocess
import sys
import time
import zmq


def main():
    p = argparse.ArgumentParser()
    p.add_argument("-n", "--nodes", type=int, default=4)
    p.add_argument("-r", "--rounds", type=int, default=40)
    p.add_argument("--base-port", type=int, default=5600)
    p.add_argument("--delay", type=float, default=0.05)
    a = p.parse_args()
    if a.nodes < 2 or a.rounds < 1:
        p.error("nodes >= 2 und rounds >= 1 erforderlich")

    script = __file__.replace("pushpull_ring.py", "pushpull_node.py")
    children = []
    try:
        for i in range(a.nodes):
            children.append(subprocess.Popen([
                sys.executable, script, "--id", str(i),
                "--nodes", str(a.nodes), "--base-port", str(a.base_port),
                "--rounds", str(a.rounds), "--delay", str(a.delay)
            ]))
        # PUB/SUB benötigt eine Subscription-Initialisierung nicht, dennoch
        # gibt die kurze Wartezeit allen PULL-Sockets Zeit zum Binden.
        time.sleep(1.0)

        ctx = zmq.Context()
        seed = ctx.socket(zmq.PUSH)
        seed.setsockopt(zmq.LINGER, 2000)
        seed.connect(f"tcp://127.0.0.1:{a.base_port}")
        seed.send_json({"token": 0, "hops": 0})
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
