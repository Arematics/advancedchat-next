# For the other scripts: finds JDK 25, also if another version is the default one.

is_java_25() {
    "$1/bin/java" -version 2>&1 | head -1 | grep -q '"25'
}

if [ -z "${JAVA_HOME:-}" ] || ! is_java_25 "$JAVA_HOME"; then
    found=""
    if [ -x /usr/libexec/java_home ]; then found=$(/usr/libexec/java_home -v 25 2> /dev/null || true); fi
    if [ -z "$found" ]; then
        for folder in /usr/lib/jvm/*25* "$HOME"/.sdkman/candidates/java/25*; do
            if [ -x "$folder/bin/javac" ]; then found=$folder; fi
        done
    fi
    if [ -z "$found" ] || ! is_java_25 "$found"; then
        echo "JDK 25 is needed. Install it, for example from https://adoptium.net, or set JAVA_HOME."
        exit 1
    fi
    export JAVA_HOME="$found"
fi
