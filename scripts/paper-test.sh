#!/bin/sh
# Plays through the server sync with a real Paper server on this computer.
#
#   EULA=true scripts/paper-test.sh <folder with Paper.jar> [command that starts the client]
#
# The folder is only read. Its downloads (cache, libraries, versions) are copied as well, if there are any. The server
# runs in build/paper-server and is stopped at the end. The command gets the address in the variable SERVER.
set -eu

source=$1
shift
cd "$(dirname "$0")/.."
if [ "${EULA:-}" != true ]; then
    echo "Set EULA=true if you agree to https://aka.ms/MinecraftEULA"
    exit 1
fi

./gradlew :paper:jar :paper:testPluginJar --console=plain -q

folder=$PWD/build/paper-server
port=$((20000 + $$ % 20000))
rm -rf "$folder"
mkdir -p "$folder/plugins"
cp "$source/Paper.jar" "$folder/"
for downloads in cache libraries versions; do
    if [ -d "$source/$downloads" ]; then cp -R "$source/$downloads" "$folder/"; fi
done
cp paper/build/libs/advancedchat-next-paper-*.jar paper/build/test-plugin/*.jar "$folder/plugins/"
cat > "$folder/server.properties" <<EOF
server-ip=127.0.0.1
server-port=$port
online-mode=false
white-list=false
enforce-secure-profile=false
level-type=minecraft\:flat
generate-structures=false
view-distance=3
simulation-distance=3
EOF

cd "$folder"
"${JAVA_HOME:+$JAVA_HOME/bin/}java" -Xmx2G -Dcom.mojang.eula.agree=true -jar Paper.jar --nogui > server.log 2>&1 < /dev/null &
server=$!
trap 'kill $server 2> /dev/null; wait $server || true' EXIT
cd - > /dev/null

waited=0
until grep -q "Done (" "$folder/server.log"; do
    if ! kill -0 $server 2> /dev/null || [ $waited -ge 90 ]; then
        tail -30 "$folder/server.log"
        exit 1
    fi
    sleep 1
    waited=$((waited + 1))
done

export SERVER="127.0.0.1:$port"
if [ $# -gt 0 ]; then
    "$@"
else
    ./gradlew :app-fabric:runClientGameTest -Pserver="$SERVER" --console=plain
fi
