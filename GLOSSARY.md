# Cœurs max partagés

Mod Minecraft (Fabric) qui remplace la mort sans conséquence par une réserve de vie commune et limitée.

## Langage

**Cœurs max**:
Plafond de santé commun à toute l'Équipe ; il baisse à chaque mort et la partie s'arrête quand il atteint zéro. Compté en demi-cœurs en interne, affiché en cœurs au joueur.
_Avoid_: vie, PV, santé max individuelle

**Cristal de vie**:
Objet fabriqué à partir d'une pomme dorée enchantée ; le consommer rend un cœur aux Cœurs max de toute l'Équipe.
_Avoid_: cœur, réceptacle

**Équipe**:
Tous les joueurs du monde, sans lien avec les équipes du scoreboard.
_Avoid_: groupe, team

**Partie terminée**:
État du monde atteint quand les Cœurs max tombent à 0 ; distinct de la valeur, car la santé max vanilla ne peut pas valoir 0. Seul un op le lève.
_Avoid_: game over, mort définitive
