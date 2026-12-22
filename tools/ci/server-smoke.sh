#!/usr/bin/env bash
# Démarre un vrai serveur dédié avec le mod (monde Lucky Skyblock), attend « Done », puis l'arrête.
# Échoue si le serveur ne démarre pas, ou si une erreur de mixin / exception du mod apparaît.
set -u
mkdir -p run
echo "eula=true" > run/eula.txt
printf 'level-type=cobblemonluckyskyblock\\:lucky\nonline-mode=false\nspawn-protection=0\n' > run/server.properties
rm -rf run/world run/logs
./gradlew runServer --args="--nogui" > server-smoke.log 2>&1 &
PID=$!
for i in $(seq 1 120); do
  if grep -q "Done (" server-smoke.log 2>/dev/null; then break; fi
  if ! kill -0 $PID 2>/dev/null; then break; fi
  sleep 3
done
sleep 15  # quelques secondes de ticks (la partie commence)
# Arrête seulement le serveur lancé par ce script : on le reconnaît à son dossier de travail (run/ de ce dépôt).
for p in $(pgrep -f "devlaunchinjector|KnotServer"); do
  [ "$(readlink "/proc/$p/cwd")" = "$PWD/run" ] && kill "$p"
done
kill $PID 2>/dev/null
sleep 3
status=0
grep -q "Done (" server-smoke.log || { echo "ÉCHEC : le serveur n'a pas atteint Done"; status=1; }
grep -q "Poké Ball posée" server-smoke.log || { echo "ÉCHEC : Poké Ball non posée (monde Lucky Skyblock non créé ?)"; status=1; }
grep -q "Île du portail posée" server-smoke.log || { echo "ÉCHEC : île du portail non posée"; status=1; }
grep -q "Sanctuaire posé" server-smoke.log || { echo "ÉCHEC : décor de l'End non posé"; status=1; }
if grep -nE "Mixin apply.*failed|InvalidInjectionException|MixinTransformerError|NoClassDefFoundError|cobblemonluckyskyblock.*(Exception|ERROR)" server-smoke.log; then
  echo "ÉCHEC : erreur du mod ou de mixin"; status=1
fi
tail -n 30 server-smoke.log
exit $status
