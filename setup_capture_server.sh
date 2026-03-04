#!/bin/bash

echo "=== Installation du serveur de capture Argos ==="

# Créer la structure des dossiers
echo "Création des dossiers..."
mkdir -p /home/kali/argos/{templates,captures,logs}

# Installer Flask si nécessaire
echo "Installation de Flask..."
pip3 install flask

# Créer le service systemd pour le serveur de capture
echo "Création du service systemd..."
sudo tee /etc/systemd/system/argos-capture.service > /dev/null <<EOF
[Unit]
Description=Argos Capture Server
After=network.target

[Service]
Type=simple
User=kali
WorkingDirectory=/home/kali/argos
ExecStart=/usr/bin/python3 /home/kali/argos/capture_server.py
Restart=on-failure
Environment="PYTHONUNBUFFERED=1"

[Install]
WantedBy=multi-user.target
EOF

# Recharger systemd
sudo systemctl daemon-reload

echo "=== Installation terminée ==="
echo "Pour démarrer le serveur : sudo systemctl start argos-capture"
echo "Pour l'activer au démarrage : sudo systemctl enable argos-capture"
echo "Les templates HTML seront dans : /home/kali/argos/templates/"
echo "Les captures seront dans : /home/kali/argos/captures/"