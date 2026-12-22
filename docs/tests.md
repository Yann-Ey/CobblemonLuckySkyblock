# Tests

## Automatiques (CI)
- `TrainerLevelTest` : niveau des dresseurs.
- `TrainerGameTest` : chaque ligne d'équipe est valide ; combat complet contre le Rival, Méga-Évolution constatée dans le journal de Showdown. Le porteur de la gemme y est mis en tête d'équipe.
- `server-smoke.sh` : un serveur démarre sur le monde Lucky Skyblock et pose la Ball.
- `BallMotionTest`, `LuckyDrawsTest` : mouvement, paliers, poids.
- `LuckyBallGameTest` : identifiants de la config, 20 parties simulées de 1 000 casses sans blocage, vraie casse, tremblement, surprises.

## À voir en jeu
- [x] Apparence des quatre paliers, fissures, trois secousses (captures du 2026-12-22).
- [ ] Rythme : 1 seconde par casse, et temps réel pour atteindre chaque palier.
- [ ] Sons.
- [ ] `/lucky dresseur rival` : modèle du dresseur, distance, animation de la Méga.
- [ ] Difficulté des cinq équipes.
- [ ] Le type de monde « Lucky Skyblock Cobblemon » apparaît à la création.
