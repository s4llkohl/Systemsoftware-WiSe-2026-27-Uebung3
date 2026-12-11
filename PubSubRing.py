import subprocess
import sys
import time
import zmq

N, MAX_RUNS, BASE_PORT = 4, 5, 5560

ctx = zmq.Context()
pub = ctx.socket(zmq.PUB)                               
pub.bind(f"tcp://127.0.0.1:{BASE_PORT + N}")

procs = [subprocess.Popen([sys.executable, "pub_sub_node.py", str(i), str(N), str(MAX_RUNS)])
         for i in range(N)]

time.sleep(2)                                           
pub.send_multipart([str(N - 1).encode(), b"0"])         

for p in procs:
    p.wait()
ctx.destroy(linger=0)
print("Ring beendet")