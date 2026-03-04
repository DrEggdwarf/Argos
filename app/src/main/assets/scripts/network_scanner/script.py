import subprocess
import json

print("=== Network Scanner ===")
print("Scanning for available networks...")

# Simulation d'un scan réseau
networks = [
    {"ssid": "FreeWifi", "security": "OPEN", "signal": -45},
    {"ssid": "Livebox-1234", "security": "WPA2", "signal": -60},
    {"ssid": "Neighbor_WiFi", "security": "WPA", "signal": -70}
]

for network in networks:
    print(f"SSID: {network['ssid']}")
    print(f"Security: {network['security']}")
    print(f"Signal: {network['signal']} dBm")
    print("-" * 30)

print(f"Found {len(networks)} networks")
