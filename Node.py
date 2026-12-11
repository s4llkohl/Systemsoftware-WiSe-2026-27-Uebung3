import sys
import time

node_id = sys.argv[1]
max_runs = int(sys.argv[2])

for _ in range(max_runs):
    token = int(sys.stdin.readline())                                 
    print(f"Node {node_id}: Token {token}", file=sys.stderr, flush=True)  
    time.sleep(1)                                                     
    token += 1                                                        
    print(token, flush=True)                                          
