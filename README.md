<p align="center">
  <img src="docs/logo.png" width="256" alt="Logo de Cobblemon Lucky Skyblock">
</p>

# Cobblemon Lucky Skyblock

Mod Fabric 1.21.1 pour Cobblemon 1.8.4, pensé pour une aventure solo filmée : une Poké Ball vivante au-dessus du vide donne à chaque casse un bloc, un objet ou un Pokémon. Ensuite viennent l'End et Giratina, puis le Conseil des 4 et le Rival.

## État
- [x] Monde vide « Lucky Skyblock » avec la Ball comme seul bloc
- [x] Combat contre un dresseur joué par le jeu, avec une vraie Méga-Évolution
- [x] Poké Ball vivante : quatre paliers, tirages, tremblement avant un tirage rare, anti-blocage
- [ ] Île du portail, End et Giratina
- [ ] Ligue complète et écran de fin

## Commandes de test (opérateur)
- `/lucky palier <1-4>` : passe directement à un palier.
- `/lucky tirer <bloc|objet|pokemon|legendaire|surprise>` : fait sortir un tirage tout de suite.
- `/lucky graine <nombre>` : rend les tirages rejouables.

## Essayer un dresseur
Avec au moins un Pokémon dans l'équipe et les commandes activées : `/lucky dresseur rival` (ou `glace`, `combat`, `spectre`, `dragon`).
Les équipes et les niveaux se règlent dans `config/cobblemonluckyskyblock.json`.

## Mods nécessaires
Fabric API, Fabric Language Kotlin, Cobblemon 1.8.4. Pour la partie complète : Mega Showdown (avec Accessories, oωo et Architectury) et Complete Cobblemon Collection (modèle de Giratina).

Documentation : [conception](docs/conception.md), [décisions](docs/decisions.md), [pièges](docs/pitfalls.md), [tests](docs/tests.md).

## Logo

Leveinard dans une Poké Ball ouverte, un bloc « ? » dans les mains, photographié dans le jeu avec le Studio photo de [BrollStudio](https://github.com/Yann-Ey/BrollStudio). Le modèle de Leveinard vient de [Cobblemon](https://modrinth.com/mod/cobblemon), sous licence [CC BY-NC 3.0](https://creativecommons.org/licenses/by-nc/3.0/deed.fr) : pas d'usage commercial du logo.
