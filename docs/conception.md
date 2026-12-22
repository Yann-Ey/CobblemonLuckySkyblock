# Conception

Version complète et à jour : https://claude.ai/artifact/SdigYxdVPXqATcyVj3xRN2

1. **Poké Ball vivante** au-dessus du vide : chaque casse donne un bloc, un objet ou un Pokémon. Quatre paliers selon le nombre de casses (0, 150, 400, 750). Elle tremble trois fois avant un tirage rare.
2. **Île du portail** à 200 blocs (`world/PortalIsland`) : un œil de l'Ender lancé montre la direction, les 12 yeux ouvrent le portail. Puis l'**End** : sanctuaire façon Monde Distorsion et Colonnes Lances, avec Giratina Forme Originelle niveau 75, ou niveau moyen de l'équipe + 5 si elle est plus forte. À l'arrivée, un camp (`end/Camp`) : machine de soin infinie et plaque qui ramène à la Ball.
3. **Tour de la Ligue** : l'anneau du sanctuaire devient un portail quand Giratina est capturé ou K.O. Il mène au pied de la tour. Au sommet attend le **Rival, un vrai joueur** (un ami de Yann). Pas de Conseil des 4.

## L'End et la tour (fait)
- `end/Sanctuary` calcule le décor, `end/DistortionWorld` le pose au premier lancement. L'End a son propre type de dimension : pas de dragon.
- `end/GiratinaBoss` : il surgit quand un joueur entre dans l'arène. Les Balls rebondissent tant qu'il a plus d'un tiers de sa vie (sinon une Master Ball sauterait le combat). Il joue avec la meilleure IA de Cobblemon et récupère toute sa vie si le combat s'arrête sans qu'il soit battu.
- `end/LeaguePortal` : le portail s'ouvre du centre vers le bord.
- `end/LeagueTower` : la tour se pose petit à petit dès l'arrivée dans l'End. La plaque de pression du premier étage mène au sommet.
- Tournage : `/lucky rival <joueur>` place l'ami au sommet. Sans Pokémon, il reçoit l'équipe du Rival au niveau moyen du challenger + 2. `/lucky giratina` et `/lucky portail` servent de plan de secours.
- Une fois dans l'End, on ne revient à l'île qu'en mourant ; le portail reste ouvert.

## Dresseurs (fait)
Reste utile pour s'entraîner seul : `/lucky dresseur rival`. Un dresseur est un PNJ de Cobblemon (`trainer/TrainerBattles`). Son équipe vient de la config, son niveau suit la moyenne de l'équipe du joueur. `trainer/TrainerMega` lui fait utiliser la Méga-Évolution. Son apparence est celle du PNJ par défaut pour l'instant.

## La Ball (fait)
- `ball/` : le bloc, son mouvement (`BallMotion`) et la casse (`LuckyBall`). Elle est indestructible : la casse est annulée et remplacée par un tirage.
- `draw/` : le tirage (`LuckyDraws`), ce qui sort (`Rewards`), les surprises (`Surprises`) et l'avancement sauvegardé (`LuckyState`).
- Anti-blocage (`guarantees` dans la config) : « au bout de N casses, la Ball en a donné au moins tant ». Terre, pousse, Poké Balls, pierre, eau, un Pokémon volant, un Méga-Bracelet et 14 yeux de l'Ender (12 et 2 de secours).
- Les apparitions naturelles de Cobblemon sont coupées par la règle de jeu `doPokemonSpawning`.
- Le modèle et les textures se régénèrent avec `python3 tools/assets/gen_lucky_ball.py`.
