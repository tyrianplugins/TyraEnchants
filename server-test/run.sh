#!/usr/bin/env bash
# Usage: run.sh <plugin jar>
# Starts Purpur with the plugin in the folder server-test/server and lets a player mine there.
set -euo pipefail
jar=$(realpath "$1")
cd "$(dirname "$0")"
npm ci --no-audit --no-fund
rm -rf server && mkdir -p server/plugins && cd server
cp "$jar" plugins/
curl -fsSL --retry 3 -o server.jar https://api.purpurmc.org/v2/purpur/1.21.11/latest/download
cat > server.properties <<'P'
online-mode=false
level-type=minecraft\:flat
generate-structures=false
spawn-protection=0
view-distance=4
P

mkfifo console
timeout 900 java -Xmx2G -Dcom.mojang.eula.agree=true -jar server.jar --nogui < console > server.log 2>&1 &
server=$!
exec 3> console
for _ in $(seq 1 180); do
  grep -q 'Done (' server.log && break
  kill -0 $server 2>/dev/null || break
  sleep 2
done
result=0
if grep -q 'Done (' server.log; then
  timeout 400 node ../test.mjs console server.log plugins/TyraEnchants/config.yml || result=1
  echo stop >&3 || true
else
  echo "The server didn't start"
  result=1
fi
exec 3>&-
wait $server || true
cat server.log
if grep -E 'at .*com\.tyrianplugins\.|Could not (load|pass event)|Error occurred while enabling' server.log; then
  echo "The plugin caused errors, see above"
  result=1
fi
exit $result
