#!/bin/sh
# Uploads the jars of a release to Modrinth, one version for each loader. Needs MODRINTH_TOKEN with the scope
# VERSION_CREATE and MODRINTH_PROJECT. Only prints what it would send if DRY_RUN is set.
set -eu

version=$1
folder=$2
notes=$3
minecraft=$(sed -n 's/^minecraft_version=//p' "$(dirname "$0")/../gradle.properties")
case "$version" in
    *-*) type=beta ;;
    *) type=release ;;
esac

upload() {
    loader=$1
    name=$2
    jar=$3
    dependencies=$4
    data=$(jq -n \
        --arg project "$MODRINTH_PROJECT" --arg name "$name $version" --arg number "$version+$loader" \
        --arg type "$type" --arg loader "$loader" --arg minecraft "$minecraft" --rawfile notes "$notes" \
        --argjson dependencies "$dependencies" \
        '{project_id: $project, name: $name, version_number: $number, version_type: $type, loaders: [$loader],
          game_versions: [$minecraft], changelog: $notes, dependencies: $dependencies, featured: false,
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
    echo "Uploaded $name $version"
}

fabric_api='[{"project_id": "P7dR8mSH", "dependency_type": "required"}]'
upload fabric "AdvancedChat Next" "$folder/advancedchat-next-$version.jar" "$fabric_api"
upload paper "AdvancedChat Next for Paper" "$folder/advancedchat-next-paper-$version.jar" '[]'
upload velocity "AdvancedChat Next for Velocity" "$folder/advancedchat-next-velocity-$version.jar" '[]'
