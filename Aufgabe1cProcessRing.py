import os
import subprocess
import sys

N = 4          
MAX_RUNS = 5   

pipes = [os.pipe() for _ in range(N)]

procs = [
    subprocess.Popen(
        [sys.executable, "Node.py", str(i), str(MAX_RUNS)],
        stdin=pipes[i][0],
        stdout=pipes[(i + 1) % N][1],
    )
    for i in range(N)
]

os.write(pipes[0][1], b"0\n")  

for p in procs:
    p.wait()
print("Ring beendet")