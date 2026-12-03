#!/bin/sh
# Starts a virtual screen, the game, a VNC server, and the noVNC web page on $PORT.
export DISPLAY=:99
Xvfb :99 -screen 0 900x640x24 &
sleep 2

# Keep the game running: if it closes, start it again
(while true; do
  java -Xmx256m -Dprism.order=sw --module-path lib --add-modules javafx.controls -cp classes game.Main
  sleep 1
done) &

x11vnc -display :99 -forever -shared -nopw -quiet &
exec websockify --web /usr/share/novnc "${PORT:-10000}" localhost:5900
