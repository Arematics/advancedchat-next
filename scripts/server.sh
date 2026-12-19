#!/bin/sh
# Starts a Paper server with the plugin, for trying it out. Only this computer can join. Stop it with "stop".
#
#   EULA=true scripts/server.sh [folder with Paper.jar]
#
# Without a folder Paper is downloaded from papermc.io, about 55 MB, and Paper then downloads Minecraft. World and
# settings stay in run/server. Delete that folder to start again.
#
# Players are not checked by Mojang here (online-mode=false), so never open this server to others.
set -eu

version=26.3
cd "$(dirname "$0")/.."
. scripts/java.sh
if [ "${EULA:-}" != true ]; then
    echo "Set EULA=true if you agree to https://aka.ms/MinecraftEULA"
    exit 1
fi

folder=$PWD/run/server
mkdir -p "$folder/plugins"
if [ $# -gt 0 ]; then
    cp "$1/Paper.jar" "$folder/"
    for downloads in cache libraries versions; do
        if [ -d "$1/$downloads" ] && [ ! -d "$folder/$downloads" ]; then cp -R "$1/$downloads" "$folder/"; fi
    done
elif [ ! -f "$folder/Paper.jar" ]; then
    build=$(curl -fsS "https://fill.papermc.io/v3/projects/paper/versions/$version/builds/latest")
    url=$(printf %s "$build" | grep -o 'https://fill-data[^"]*\.jar' | head -1)
    sum=$(printf %s "$build" | grep -o '"sha256":"[0-9a-f]*"' | head -1 | cut -d'"' -f4)
    echo "Downloading $url"
    curl -fL --progress-bar -o "$folder/Paper.jar.part" "$url"
    if command -v sha256sum > /dev/null; then
        actual=$(sha256sum "$folder/Paper.jar.part")
    else
        actual=$(shasum -a 256 "$folder/Paper.jar.part")
    fi
    if [ -z "$sum" ] || [ "${actual%% *}" != "$sum" ]; then
        echo "The download is damaged, please try again"
        exit 1
    fi
    mv "$folder/Paper.jar.part" "$folder/Paper.jar"
fi

./gradlew :paper:jar --console=plain -q
rm -f "$folder"/plugins/advancedchat-next-paper-*.jar
cp paper/build/libs/advancedchat-next-paper-*.jar "$folder/plugins/"

if [ ! -f "$folder/server.properties" ]; then
    cat > "$folder/server.properties" <<EOF
server-ip=127.0.0.1
server-port=${PORT:-25565}
online-mode=false
white-list=false
enforce-secure-profile=false
gamemode=creative
level-type=minecraft\:flat
EOF
fi

cd "$folder"
exec "$JAVA_HOME/bin/java" -Xmx2G -Dcom.mojang.eula.agree=true -jar Paper.jar --nogui
