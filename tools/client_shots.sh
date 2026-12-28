#!/usr/bin/env bash
# Runs the client on a virtual screen, without sound, and photographs everything into run/client/shots.
# Needs kwin_wayland. An argument picks parts: items,jei,world,hand,screens,advancements,scenes
# PACK=<name> uses run/<name> instead, MEMORY=<size> gives the game more.
cd "$(dirname "$0")/.."
game=run/${PACK:-client}
hidden=$PWD/$game/hidden
mkdir -p "$hidden"/{run,config,cache} "$game/shots"
chmod 700 "$hidden/run"
printf '#!/usr/bin/env bash\nexec ./gradlew --offline runClientShots -Pshots=%s -Ppack=%s -Pmemory=%s --console=plain\n' "$1" "${PACK:-client}" "${MEMORY:-3G}" > "$hidden/run.sh"
chmod +x "$hidden/run.sh"
unset DISPLAY WAYLAND_DISPLAY DBUS_SESSION_BUS_ADDRESS PIPEWIRE_REMOTE
export XDG_RUNTIME_DIR=$hidden/run XDG_CONFIG_HOME=$hidden/config XDG_CACHE_HOME=$hidden/cache ALSOFT_DRIVERS=null PULSE_SERVER=none
exec timeout "${SHOTS_TIMEOUT:-240}" dbus-run-session -- kwin_wayland --virtual --width 1920 --height 1080 --no-lockscreen --no-global-shortcuts \
    --no-kactivities --xwayland --socket bloodforge-shots --exit-with-session "$hidden/run.sh" > "$game/run.log" 2>&1
