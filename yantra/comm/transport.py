import socket
import json
import threading

class TransportError(Exception):
    pass

class LocalSocketTransport:
    """
    A minimal TCP socket transport strictly bound to localhost for Phase 4 simulation.
    Handles framing using newline delimiters.
    """
    def __init__(self, host="127.0.0.1", port=9999):
        self.host = host
        self.port = port
        self.sock = None
        self.conn = None
        
    def host_server(self, callback):
        """Starts a blocking server loop (used by endpoint)."""
        self.sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        self.sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        self.sock.bind((self.host, self.port))
        self.sock.listen(1)
        self.sock.settimeout(2.0)
        self._running = True
        
        while self._running:
            try:
                conn, addr = self.sock.accept()
                self.conn = conn
                self._handle_client(conn, callback)
            except socket.timeout:
                continue
            except Exception:
                break
                
    def _handle_client(self, conn, callback):
        buffer = ""
        conn.settimeout(2.0)
        while self._running:
            try:
                data = conn.recv(4096)
                if not data:
                    break
                buffer += data.decode('utf-8')
                while '\n' in buffer:
                    line, buffer = buffer.split('\n', 1)
                    if line.strip():
                        # Route message up
                        try:
                            msg = json.loads(line)
                            response = callback(msg)
                            if response:
                                self.send(response, conn)
                        except Exception as e:
                            print(f"Transport inner error: {e}")
            except socket.timeout:
                continue
            except Exception:
                break
                
    def connect(self):
        """Used by client to connect to the server."""
        self.sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        self.sock.settimeout(5.0)
        try:
            self.sock.connect((self.host, self.port))
            self.conn = self.sock
        except Exception as e:
            raise TransportError(f"Connection failed: {e}")
            
    def send(self, message: dict, target_conn=None):
        if not target_conn:
            target_conn = self.conn
        if not target_conn:
            raise TransportError("Not connected")
            
        data = json.dumps(message) + '\n'
        target_conn.sendall(data.encode('utf-8'))
        
    def receive(self, timeout=5.0) -> dict:
        """Synchronous receive for client"""
        if not self.conn:
            raise TransportError("Not connected")
            
        self.conn.settimeout(timeout)
        buffer = ""
        try:
            while True:
                data = self.conn.recv(4096)
                if not data:
                    raise TransportError("Connection closed by peer")
                buffer += data.decode('utf-8')
                if '\n' in buffer:
                    line, _ = buffer.split('\n', 1)
                    return json.loads(line)
        except socket.timeout:
            raise TimeoutError("Receive timed out")
            
    def stop(self):
        self._running = False
        if self.conn:
            self.conn.close()
        if self.sock:
            self.sock.close()
