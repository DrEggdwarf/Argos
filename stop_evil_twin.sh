#!/bin/bash

echo "=== Arrêt Evil Twin ==="

# Arrêter les processus
echo "Arrêt des services..."
sudo pkill -f "hostapd.*wlan1" 2>/dev/null
sudo pkill -f "dnsmasq.*wlan1" 2>/dev/null
sudo pkill -f "capture_server.py" 2>/dev/null

# Tuer via les PID files si ils existent
[ -f /tmp/hostapd_evil.pid ] && sudo kill $(cat /tmp/hostapd_evil.pid) 2>/dev/null && rm /tmp/hostapd_evil.pid
[ -f /tmp/dnsmasq_evil.pid ] && sudo kill $(cat /tmp/dnsmasq_evil.pid) 2>/dev/null && rm /tmp/dnsmasq_evil.pid
[ -f /tmp/capture_server.pid ] && sudo kill $(cat /tmp/capture_server.pid) 2>/dev/null && rm /tmp/capture_server.pid

# Nettoyer iptables
echo "Nettoyage iptables..."
sudo iptables -t nat -F PREROUTING 2>/dev/null

# Désactiver l'interface
echo "Désactivation wlan1..."
sudo ip link set wlan1 down
sudo ip addr flush dev wlan1

echo "Evil Twin arrêté avec succès"