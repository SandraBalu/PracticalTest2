#!/usr/bin/env python3
"""
CERINTA 4a: Server Python care returneaza data si ora curenta
Serverul ruleaza intr-o bucla infinita si trimite timpul la fiecare secunda
Testeaza cu: telnet localhost 5000 sau nc localhost 5000
"""

import socket
import datetime
import time

# Configurare server
HOST = '0.0.0.0'  # Accepta conexiuni de pe orice interfata
PORT = 5001       # Portul pe care asculta serverul

def main():
    # Creare socket TCP
    server_socket = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    server_socket.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    
    try:
        # Bind la adresa si port
        server_socket.bind((HOST, PORT))
        server_socket.listen(5)
        print(f"[SERVER] Serverul ruleaza pe {HOST}:{PORT}")
        print(f"[SERVER] Testeaza cu: telnet localhost {PORT}")
        print(f"[SERVER] Sau cu: nc localhost {PORT}")
        print("[SERVER] Apasa Ctrl+C pentru a opri serverul")
        
        while True:
            # Asteapta conexiuni de la clienti
            print("\n[SERVER] Astept conexiune de la client...")
            client_socket, client_address = server_socket.accept()
            print(f"[SERVER] Client conectat: {client_address}")
            
            try:
                # CERINTA 4a: Bucla infinita care trimite data si ora curenta
                while True:
                    # Obtine timpul curent folosind datetime.now().strftime()
                    current_time = datetime.datetime.now().strftime("%H:%M:%S")
                    message = f"{current_time}\n"
                    
                    # Trimite timpul catre client
                    client_socket.send(message.encode('utf-8'))
                    print(f"[SERVER] Trimis: {current_time}")
                    
                    # Asteapta 1 secunda inainte de a trimite din nou
                    time.sleep(1)
                    
            except (BrokenPipeError, ConnectionResetError):
                print(f"[SERVER] Clientul {client_address} s-a deconectat")
            finally:
                client_socket.close()
                
    except KeyboardInterrupt:
        print("\n[SERVER] Serverul se opreste...")
    finally:
        server_socket.close()
        print("[SERVER] Server oprit.")

if __name__ == "__main__":
    main()
