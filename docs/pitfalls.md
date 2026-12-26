# Pièges connus (à lire avant de coder)

- **Cobblemon 1.8 en dev** : il faut GraalVM en `localRuntime` (sinon le jeu se fige au chargement, `NoClassDefFoundError: org/graalvm/polyglot/HostAccess`).
- **Serveur de dev** : icu4j (bibliothèque client de Minecraft) est retiré par Loom ; GraalVM en a besoin → `devServerExtra` dans build.gradle. Testé par `tools/ci/server-smoke.sh` en CI.
- **Fonctions Kotlin de Cobblemon depuis Java** : compagnon → `PokemonProperties.Companion.parse(...)` ; paramètres par défaut non générés → les passer tous (`createEntity(level, null)`) ; observables → `subscribe(Priority.NORMAL, e -> { ...; return Unit.INSTANCE; })`.
- **Bloc « indestructible » qu'on casse** : annuler la casse côté serveur ne suffit pas, le jeu du joueur enlève le bloc sans attendre et le joueur commence à tomber. `LuckyBallBlock.destroy` le remet aussitôt côté client.
- **Bloc animé et lumière** : `tesselateBlock` prend la lumière des blocs voisins quand la collision est un cube plein, donc les côtés deviennent noirs dès qu'on construit autour. `LuckyBallRenderer` utilise `renderModel` avec la lumière du bloc lui-même. Tester un modèle entouré de blocs, pas seulement dans le vide.
- **Ne jamais recompiler pendant qu'un jeu de test tourne** (jar verrouillé sous Windows, crash).
- Noms français des Pokémon : vérifier (ex. Lewsor = Elgyem, Neitram = Beheeyem).
- **`implemented: true` dans les sources Cobblemon ≠ modèle livré** : Cobblemon 1.8.4 n'a pas de modèle pour Deoxys et Heatran. Toujours vérifier `assets/cobblemon/bedrock/pokemon/models/<n°>_<nom>/` dans le jar. Modèles fournis par Complete Cobblemon Collection.
- **GameTest et temps réel** : le serveur de test ne se limite pas à 20 ticks par seconde (plus de 1 000 mesurés). Un combat avance en temps réel, donc sa limite doit être en secondes, pas en `timeoutTicks`.
- **GameTest** : deux tests qui touchent le même état global (le combat du Rival, plus tard la Poké Ball) doivent avoir des `batch` différents, sinon ils tournent en même temps et se marchent dessus.
- **Pokémon volant créé par le mod** : il peut cesser de voler et tomber dans le vide → `setBehaviourFlag(FLYING, true)` + un sol sous lui + remise en place s'il tombe.

## Méga-Évolution d'un dresseur (prouvée le 2026-12-22)
L'IA de Cobblemon n'utilise jamais les gimmicks. `BattleActorMixin` ajoute `gimmickID = "mega"` à la première attaque du Pokémon qui peut méga-évoluer (gemme de Mega Showdown tenue). La transformation passe par Showdown : `TrainerGameTest` vérifie la ligne `|-mega|` dans le journal du combat. `MegaGimmick.megaEvolveInBattle` seul ne change que le **modèle**, pas les stats.

## Mega Showdown en dev et dans les GameTests (2026-12-22)
- `owo-lib` a besoin de ses jars imbriqués (`NoClassDefFoundError: io/wispforest/endec/util/MapCarrier`), que le mode dev ne charge pas → tâche `extractOwoLibs`.
- `owo-lib` pose la question de l'EULA dans la console : un serveur sans écran attend pour toujours → `eula.txt` écrit avant `runGametest`.
- Ses registres se chargent sur un évènement d'Architectury qui ne part pas sur le serveur de GameTest → `GameTestSetup`.
- Le vrai serveur et le vrai jeu ne sont pas concernés par ces trois points.

## Mixin client sans refmap = crash dans le vrai jeu (2026-12-21)
Avec `splitEnvironmentSourceSets`, Loom écrit un refmap par source set (`client-<nom>-refmap.json`). Un mixin client déclaré dans la config du source set main utilise le refmap main, où il n'est pas : le jeu de test marche (noms lisibles), le vrai jeu plante. Les mixins client vont dans `src/client/resources/cobblemonluckyskyblock.client.mixins.json`. `tools/ci/check_jar.py` le vérifie dans la CI. Toujours tester le .jar final dans un vrai profil avant tournage.

## Téléporter depuis `entityInside` (2026-12-22)
- **Téléporter depuis `entityInside`** : dans la même dimension, Minecraft remet ensuite la position du pas en cours et annule la téléportation (constaté avec le portail de la Ligue). Noter le joueur et le déplacer à la fin du tick.

## Un Pokémon sauvage joue au hasard, même un boss (2026-12-22)
Cobblemon donne `RandomBattleAI` à tout Pokémon sauvage. Giratina perdait donc contre n'importe quelle équipe de fin de partie. `GiratinaBoss.sharpen` lui met `StrongBattleAI` sur `BATTLE_STARTED_PRE`, via `AIBattleActorAccessor`.

## Le fichier de config garde les anciennes valeurs (2026-12-22)
Les valeurs par défaut sont écrites dans le fichier au premier lancement : les changer dans le code ne fait rien chez quelqu'un qui a déjà joué. Augmenter `LuckyConfig.VERSION` à chaque changement d'équilibre.
- **Complete Cobblemon Collection 1.8.4 peut fermer le jeu** : certains modèles citent des animations absentes (vu avec Arceus, à son premier clignement d'yeux ; Heatran et une quarantaine d'autres ont le même défaut dans leurs fichiers). `MissingAnimationMixin` (client, repris de CobblemonAlchemy) joue l'animation du même nom si elle existe ailleurs, sinon rien.

## Enregistrement toutes les 30 s (2026-12-25)
- Minecraft n'enregistre les joueurs que toutes les 5 min, mais les blocs et coffres en continu. `PlayerSaves` enregistre donc les joueurs et la progression toutes les 30 s, comme Cobblemon ses équipes.
- Les fichiers sont écrits hors du fil du jeu : sur le PC de Yann, `PlayerList.saveAll()` y prenait 41 ms en général, une fois 1,1 s. Attendre la fin de l'écriture (`writing.join()`) avant que Minecraft n'écrive les mêmes.
- Ne pas appeler `saveEverything` à la place : il réécrit aussi les entités et les chunks.
- En solo, l'inventaire de l'hôte est relu dans `level.dat`, pas dans `playerdata`.
- Restent à 5 min : succès, statistiques, objets posés au sol et autres entités. Mettre le jeu en pause en solo enregistre tout.
