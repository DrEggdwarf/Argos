#!/bin/bash
#
# Script de configuration du Raspberry Pi pour Argos
# Ce script configure les interfaces réseau correctement :
# - wlan0 : Hotspot de management (192.168.50.1) pour contrôler le Pi
# - wlan1 : Interface pour l'Evil Twin (192.168.100.1) pour les victimes
#

echo "=== Configuration du Raspberry Pi pour Argos ==="
echo "Ce script va configurer :"
echo "- wlan0 comme hotspot de management (SSID: Kali-Management)"
echo "- wlan1 pour l'Evil Twin (configurable depuis l'app)"
echo ""

# 1. Arrêter les services existants
echo "Arrêt des services existants..."
sudo systemctl stop hostapd
sudo systemctl stop dnsmasq

# 2. Sauvegarder les configurations actuelles
echo "Sauvegarde des configurations..."
sudo cp /etc/hostapd/hostapd.conf /etc/hostapd/hostapd.conf.backup.$(date +%Y%m%d-%H%M%S)
sudo cp /etc/dnsmasq.conf /etc/dnsmasq.conf.backup.$(date +%Y%m%d-%H%M%S) 2>/dev/null

# 3. Créer la configuration hostapd pour wlan0 (management)
echo "Configuration de hostapd pour le management..."
sudo tee /etc/hostapd/hostapd-management.conf > /dev/null <<EOF
interface=wlan0
driver=nl80211
ssid=Kali-Management
hw_mode=g
channel=1
wmm_enabled=0
macaddr_acl=0
auth_algs=1
ignore_broadcast_ssid=0
wpa=2
wpa_passphrase=kaliargos
wpa_key_mgmt=WPA-PSK
wpa_pairwise=TKIP
rsn_pairwise=CCMP
EOF

# 4. Créer la configuration dnsmasq pour wlan0
echo "Configuration de dnsmasq pour le management..."
sudo tee /etc/dnsmasq-management.conf > /dev/null <<EOF
# Configuration pour le hotspot de management
interface=wlan0
bind-interfaces
listen-address=192.168.50.1

# DHCP pour les clients de management
dhcp-range=192.168.50.10,192.168.50.100,12h
dhcp-option=3,192.168.50.1
dhcp-option=6,8.8.8.8,8.8.4.4

# Pas de DNS spoofing sur le management
EOF

# 5. Créer le script de démarrage du management
echo "Création du script de démarrage..."
sudo tee /usr/local/bin/start-management-hotspot.sh > /dev/null <<'EOF'
#!/bin/bash

# Configuration de l'interface wlan0
sudo ifconfig wlan0 down
sudo ifconfig wlan0 192.168.50.1 netmask 255.255.255.0 up

# Démarrer dnsmasq pour le management
sudo dnsmasq -C /etc/dnsmasq-management.conf -x /var/run/dnsmasq-management.pid

# Démarrer hostapd pour le management
sudo hostapd /etc/hostapd/hostapd-management.conf -B -P /var/run/hostapd-management.pid

# Activer le forwarding IP pour partager Internet si disponible
echo 1 > /proc/sys/net/ipv4/ip_forward

# Si eth0 a Internet, partager la connexion
if ip route | grep -q "default.*eth0"; then
    iptables -t nat -A POSTROUTING -o eth0 -j MASQUERADE
    iptables -A FORWARD -i wlan0 -o eth0 -j ACCEPT
    iptables -A FORWARD -i eth0 -o wlan0 -m state --state RELATED,ESTABLISHED -j ACCEPT
    echo "Partage Internet depuis eth0 activé"
fi

echo "Hotspot de management démarré sur wlan0 (192.168.50.1)"
EOF

sudo chmod +x /usr/local/bin/start-management-hotspot.sh

# 6. Créer un service systemd pour le management
echo "Création du service systemd..."
sudo tee /etc/systemd/system/argos-management.service > /dev/null <<EOF
[Unit]
Description=Argos Management Hotspot
After=network.target

[Service]
Type=oneshot
RemainAfterExit=yes
ExecStart=/usr/local/bin/start-management-hotspot.sh
ExecStop=/bin/bash -c 'kill \$(cat /var/run/hostapd-management.pid) 2>/dev/null; kill \$(cat /var/run/dnsmasq-management.pid) 2>/dev/null'

[Install]
WantedBy=multi-user.target
EOF

# 7. Désactiver le service hostapd par défaut
echo "Configuration des services..."
sudo systemctl disable hostapd
sudo systemctl disable dnsmasq

# 8. Activer et démarrer le nouveau service
sudo systemctl daemon-reload
sudo systemctl enable argos-management.service
sudo systemctl start argos-management.service

# 9. Créer les dossiers nécessaires pour Argos
echo "Création des dossiers Argos..."
mkdir -p /home/kali/argos/api/templates/custom
mkdir -p /home/kali/argos/logs

# 10. Afficher le statut
echo ""
echo "=== Configuration terminée ==="
echo ""
echo "Réseau de management :"
echo "  SSID : Kali-Management"
echo "  Mot de passe : kaliargos"
echo "  IP du Pi : 192.168.50.1"
echo ""
echo "Pour vérifier le statut :"
echo "  sudo systemctl status argos-management"
echo ""
echo "Interfaces disponibles :"
ip addr show | grep -E "^[0-9]+: |inet "
echo ""
echo "Redémarrez le Pi si nécessaire : sudo reboot"