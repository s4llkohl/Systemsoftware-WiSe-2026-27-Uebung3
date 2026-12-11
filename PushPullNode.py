import sys
import time
import zmq

node_id = sys.argv[1]
in_port, out_port, max_runs = sys.argv[2], sys.argv[3], int(sys.argv[4])

ctx = zmq.Context()
pull = ctx.socket(zmq.PULL)                     
pull.bind(f"tcp://127.0.0.1:{in_port}")
push = ctx.socket(zmq.PUSH)                     
push.connect(f"tcp://127.0.0.1:{out_port}")

for _ in range(max_runs):
    token = int(pull.recv())                    
    print(f"Node {node_id}: Token {token}", flush=True)  
    time.sleep(1)                               
    push.send(str(token + 1).encode())          

ctx.destroy(linger=1000)                            