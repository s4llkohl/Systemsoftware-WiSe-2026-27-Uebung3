import os

N = 3          
MAX_RUNS = 3   


def node(node_id, read_fd, write_fd):
    for _ in range(MAX_RUNS):
        token = int.from_bytes(os.read(read_fd, 4), "big")   
        print(f"Node {node_id}: Token {token}", flush=True)   
        token += 1                                            
        os.write(write_fd, token.to_bytes(4, "big"))          
    os._exit(0)                                               


if __name__ == "__main__":
    pipes = [os.pipe() for _ in range(N)]
    for i in range(N):
        if os.fork() == 0:
            node(i, pipes[i][0], pipes[(i + 1) % N][1])
    os.write(pipes[0][1], (0).to_bytes(4, "big"))  
    for _ in range(N):
        os.wait()