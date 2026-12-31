#!/usr/bin/env bash
# Runs the in-game self-test, hidden and silent, in a throwaway game folder run/<version>.
#   scripts/selftest.sh 26.3 1.21.11      or: scripts/selftest.sh all
# MODS=/folder/with/jars adds other mods. RUN_NAME=x plays in run/x, so several runs of one version can go at once.
# CONFIG=/folder is copied to config first, for mods that need theirs.
set -u
cd "$(dirname "$0")/.."
targets=("$@")
[ "${targets[0]:-}" = all ] && mapfile -t targets < <(sed -n 's/^val targets = listOf(\(.*\))/\1/p' settings.gradle.kts | tr -d '" ' | tr , '\n')
export JAVA_HOME="${JAVA_HOME:-$(ls -d "$HOME"/.jdks/jdk-25* | tail -1)}"
failed=0
for target in "${targets[@]}"; do
    name="${RUN_NAME:-$target}"
    dir="run/$name"
    rm -rf "$dir/saves" "$dir/config" "$dir/screenshots" "$dir/options.txt" "$dir/meteor-client" "$dir/logs" "$dir/bindstack-selftest.txt"
    mkdir -p "$dir"
    [ -n "${CONFIG:-}" ] && cp -r "$CONFIG" "$dir/config"
    printf 'onboardAccessibility:false\nsoundCategory_master:0.0\ntutorialStep:none\njoinedFirstServer:true\nskipMultiplayerWarning:true\nguiScale:2\nrenderDistance:2\nmaxFps:30\npauseOnLostFocus:false\n' > "$dir/options.txt"
    log="run/selftest-$name.log"
    # No WAYLAND_DISPLAY: otherwise a real window opens instead of the hidden one
    env -u WAYLAND_DISPLAY ALSOFT_DRIVERS=null timeout "${SELFTEST_TIMEOUT:-420}" nice -n 19 xvfb-run -a -s "-screen 0 1280x720x24" \
        ./gradlew --no-daemon --max-workers=2 ":$target-fabric:runSelfTest" -PrunName="$name" ${MODS:+-PextraMods="$MODS"} ${GRADLE_ARGS:-} > "$log" 2>&1
    result=$(cat "$dir/bindstack-selftest.txt" 2>/dev/null || echo "FAIL: no result (see $log)")
    echo "$name: $result"
    case "$result" in PASS*) ;; *) failed=1 ;; esac
done
exit $failed
