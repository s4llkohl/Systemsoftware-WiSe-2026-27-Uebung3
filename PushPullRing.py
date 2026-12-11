import subprocess
import sys
import zmq

N, MAX_RUNS, BASE_PORT = 4, 5, 5550

procs = [
    subprocess.Popen([sys.executable, "push_pull_node.py", str(i),
                      str(BASE_PORT + i), str(BASE_PORT + (i + 1) % N), str(MAX_RUNS)])
    for i in range(N)
]

ctx = zmq.Context()
push = ctx.socket(zmq.PUSH)
push.connect(f"tcp://127.0.0.1:{BASE_PORT}")
push.send(b"0")                                 

for p in procs:
    p.wait()
ctx.destroy(linger=0)
print("Ring beendet")