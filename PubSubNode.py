import sys
import time
import zmq

BASE_PORT = 5560
node_id, n, max_runs = int(sys.argv[1]), int(sys.argv[2]), int(sys.argv[3])
pred = (node_id - 1) % n                                

ctx = zmq.Context()
pub = ctx.socket(zmq.PUB)                               
pub.bind(f"tcp://127.0.0.1:{BASE_PORT + node_id}")

sub = ctx.socket(zmq.SUB)
sub.connect(f"tcp://127.0.0.1:{BASE_PORT + pred}")      
sub.connect(f"tcp://127.0.0.1:{BASE_PORT + n}")         
sub.setsockopt_string(zmq.SUBSCRIBE, str(pred))         

for _ in range(max_runs):
    topic, token = sub.recv_multipart()                 
    print(f"Node {node_id}: Token {int(token)}", flush=True)  
    time.sleep(1)                                       
    pub.send_multipart([str(node_id).encode(), str(int(token) + 1).encode()])  

ctx.destroy(linger=1000)                                