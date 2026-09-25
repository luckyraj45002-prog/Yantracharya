import logging
from yantra.agents.lucky.client import LuckyCommunicationClient
from yantra.comm.transport import LocalSocketTransport
from yantra.comm.protocol import MessageType

logging.basicConfig(level=logging.INFO, format='%(message)s')

def run_hello():
    transport = LocalSocketTransport(host="127.0.0.1", port=9999)
    shared_secret = b"mock_secret_key_123"
    client = LuckyCommunicationClient(transport, shared_secret)
    
    try:
        client.connect()
        response = client.send_request(MessageType.HELLO, {})
        if response and response.get("payload", {}).get("data", {}).get("response") == "Hello from Anya!":
            logging.info("Anya connected")
        else:
            logging.error(f"Unexpected response: {response}")
    except Exception as e:
        logging.error(f"Failed: {e}")
    finally:
        client.disconnect()

if __name__ == "__main__":
    run_hello()
