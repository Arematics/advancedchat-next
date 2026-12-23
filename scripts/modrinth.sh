#!/bin/sh
# Uploads the jars of a release to Modrinth: the mod and the Paper plugin once for each Minecraft version, the Velocity
# plugin once for all of them. Needs MODRINTH_TOKEN with the scope VERSION_CREATE and MODRINTH_PROJECT.
# Every file is offered for all small updates of its version, so 26.4 also for 26.4.1. Only prints what it would send if
# DRY_RUN is set.
set -eu

version=$1
folder=$2
notes=$3
versions=$(dirname "$0")/../versions
case "$version" in
    *-*) type=beta ;;
    *) type=release ;;
esac

upload() {
    loader=$1
    name=$2
    number=$3
    minecraft=$4
    jar=$5
    dependencies=$6
    data=$(jq -n \
        --arg project "$MODRINTH_PROJECT" --arg name "$name" --arg number "$number" --arg type "$type" \
        --arg loader "$loader" --arg minecraft "$minecraft" --rawfile notes "$notes" \
        --argjson dependencies "$dependencies" \
        '{project_id: $project, name: $name, version_number: $number, version_type: $type, loaders: [$loader],
          game_versions: ($minecraft | split(" ")), changelog: $notes, dependencies: $dependencies, featured: false,
          status: "listed", file_parts: ["jar"], primary_file: "jar"}')
    test -f "$jar"
    if [ -n "${DRY_RUN:-}" ]; then
        printf '%s\n%s\n' "$jar" "$data"
        return
    fi
    curl --fail-with-body --silent --show-error --output /dev/null \
        --header "Authorization: $MODRINTH_TOKEN" --user-agent "Arematics/advancedchat-next" \
        --form-string "data=$data" --form "jar=@$jar;type=application/java-archive" \
        https://api.modrinth.com/v2/version
    echo "Uploaded $name"
}

fabric_api='[{"project_id": "P7dR8mSH", "dependency_type": "required"}]'
known_games=$(curl --fail --silent --show-error --user-agent "Arematics/advancedchat-next" \
    https://api.modrinth.com/v2/tag/game_version)
every_game=
for file in "$versions"/*/version.properties; do
    mc=$(basename "$(dirname "$file")")
    game=$(printf '%s' "$known_games" | jq -r --arg mc "$mc" \
        '[.[] | select(.version_type == "release") | .version | select(. == $mc or startswith($mc + "."))] | join(" ")')
    if [ -z "$game" ]; then
        echo "Modrinth does not know Minecraft $mc" >&2
        exit 1
    fi
    every_game="${every_game:+$every_game }$game"
    upload fabric "AdvancedChat Next $version for $mc" "$version+fabric-mc$mc" "$game" \
        "$folder/advancedchat-next-fabric-mc$mc-$version.jar" "$fabric_api"
    upload paper "AdvancedChat Next $version for Paper $mc" "$version+paper-mc$mc" "$game" \
        "$folder/advancedchat-next-paper-mc$mc-$version.jar" '[]'
done
upload velocity "AdvancedChat Next $version for Velocity" "$version+velocity" "$every_game" \
    "$folder/advancedchat-next-velocity-$version.jar" '[]'
