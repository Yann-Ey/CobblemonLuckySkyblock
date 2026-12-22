# Conception

Version complète et à jour : https://claude.ai/artifact/SdigYxdVPXqATcyVj3xRN2

1. **Poké Ball vivante** au-dessus du vide : chaque casse donne un bloc, un objet ou un Pokémon. Quatre paliers selon le nombre de casses (0, 150, 400, 750). Elle tremble trois fois avant un tirage rare.
2. **Île du portail**, puis l'**End** : Giratina niveau 75 dans un sanctuaire.
3. **Ligue** : Conseil des 4 (Glace, Combat, Spectre, Dragon ; 3 Pokémon chacun ; pas de soin entre les quatre), puis le **Rival** (6 Pokémon, niveau moyen du joueur + 2, Méga-Évolution).

## Dresseurs (fait)
Un dresseur est un PNJ de Cobblemon (`trainer/TrainerBattles`). Son équipe vient de la config, son niveau suit la moyenne de l'équipe du joueur. `trainer/TrainerMega` lui fait utiliser la Méga-Évolution. Son apparence est celle du PNJ par défaut pour l'instant.

## La Ball (fait)
- `ball/` : le bloc, son mouvement (`BallMotion`) et la casse (`LuckyBall`). Elle est indestructible : la casse est annulée et remplacée par un tirage.
- `draw/` : le tirage (`LuckyDraws`), ce qui sort (`Rewards`), les surprises (`Surprises`) et l'avancement sauvegardé (`LuckyState`).
- Anti-blocage (`guarantees` dans la config) : « au bout de N casses, la Ball en a donné au moins tant ». Terre, pousse, Poké Balls, pierre, eau, un Pokémon volant, un Méga-Bracelet et les 12 yeux de l'Ender.
- Les apparitions naturelles de Cobblemon sont coupées par la règle de jeu `doPokemonSpawning`.
- Le modèle et les textures se régénèrent avec `python3 tools/assets/gen_lucky_ball.py`.
