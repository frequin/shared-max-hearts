# Spec : Cœurs max partagés (`shared_max_hearts`)

Mod maison du modpack nomade. Minecraft Java 26.3, Fabric, Java 25. Ce document se suffit à lui-même : avec le glossaire, il permet d'implémenter le mod.

## Vocabulaire

- **Cœurs max** : plafond de santé commun à toute l'équipe ; il baisse à chaque mort et la partie s'arrête quand il atteint zéro. À éviter : vie, PV, santé max individuelle.
- **Cristal de vie** : objet fabriqué ; le consommer rend un cœur aux Cœurs max. À éviter : cœur, réceptacle.
- **Équipe** : tous les joueurs du monde, sans lien avec les équipes du scoreboard.
- **Partie terminée** : état du monde atteint quand les Cœurs max tombent à 0. C'est un état distinct de la valeur, car la santé max vanilla ne peut pas valoir 0.

Unité : en interne et dans les gamerules et commandes, les quantités se comptent en **demi-cœurs** (1 point de santé = 1 demi-cœur). Les messages au joueur les affichent en **cœurs** (ex. 7,5).

## 1. But et périmètre

Remplacer la mort sans conséquence par une réserve de vie commune et limitée. Chaque mort retire des Cœurs max à toute l'équipe. Le seul moyen d'en regagner est de fabriquer des Cristaux de vie, avec un ingrédient rare trouvé en explorant. À 0, la partie est terminée.

Le mod contient :
- la valeur commune des Cœurs max, stockée dans le monde ;
- la perte par mort ;
- l'état de partie terminée et la commande op qui le lève ;
- le Cristal de vie (`shared_max_hearts:life_crystal`) : objet, recette et usage.

Le mod est **autonome**. Il ne dépend d'aucun autre mod maison du modpack (Capsule, Mémoire de réapparition, Carte du fort) ni d'aucun mod tiers en dehors de Fabric API. Il se publie seul. Les mods qui l'entourent l'ignorent aussi : ils suivent les règles vanilla des modes de jeu (un joueur spectateur reste spectateur) sans connaître les Cœurs max.

## 2. Règles de jeu

### Valeur commune

- Une seule valeur pour tout le monde, au départ égale au plafond : 10 cœurs (20 demi-cœurs, gamerule `max_hearts`).
- Elle appartient au monde. Quand un joueur arrive ou part, elle ne change pas. Un joueur hors ligne la découvre à sa connexion.
- Elle ne change pas quand l'Ender Dragon meurt.

### Perte par mort

| Difficulté (au moment de la mort) | Perte | Gamerule (demi-cœurs) |
|---|---|---|
| Paisible | 0,5 cœur | `death_loss_peaceful` = 1 |
| Facile | 0,5 cœur | `death_loss_easy` = 1 |
| Normal | 1 cœur | `death_loss_normal` = 2 |
| Difficile | 2 cœurs | `death_loss_hard` = 4 |
| Hardcore | mod inactif | |

- Le calcul se fait en demi-cœurs entiers, sans arrondi, avec un plancher à 0.
- Toute mort effective compte : `/kill`, vide, PvP, etc. En multi, il n'y a pas de délai de grâce : deux morts rapprochées coûtent deux fois.
- Un totem d'immortalité qui se déclenche évite la mort, donc la perte.
- `keepInventory` n'a aucun effet sur la perte.

### Santé

- Les Cœurs max fixent la santé max **de base** de chaque joueur. L'absorption, le boost de santé et les bonus d'objets s'ajoutent par-dessus.
- Quand le plafond baisse, la santé courante est ramenée au nouveau plafond, sans dégâts ni mort.
- Quand le plafond monte, il n'y a pas de soin.
- Le joueur réapparaît à santé pleine (vanilla).

### Cristal de vie

- **Seule source : la fabrication** (voir section 3). Ni coffre ni mob n'en donne directement.
- Cible d'équilibrage : 3 à 4 Cristaux par partie solo, dans toutes les difficultés, quel que soit le nombre de joueurs. La rareté vient de l'ingrédient, la pomme dorée enchantée.
- **Usage** : n'importe quel joueur vivant maintient le clic droit pour le consommer. L'effet est +1 cœur (2 demi-cœurs) pour toute l'équipe.
- À la valeur du plafond, l'usage est refusé et le Cristal n'est pas consommé.
- Sous le plafond d'un demi-cœur (ex. 9,5 sur 10), l'usage est accepté : la valeur monte au plafond et l'excédent est perdu.
- En partie terminée, personne n'est vivant pour l'utiliser : la fin est définitive tant qu'un op ne la lève pas.

### Partie terminée

- Quand la valeur atteint 0, le monde passe en **partie terminée** :
  - les joueurs connectés passent tous en spectateur : le joueur qui vient de mourir à sa réapparition, les autres immédiatement ;
  - un joueur qui se connecte ensuite passe en spectateur à sa connexion ;
  - le monde est conservé.
- Un joueur qu'un op remet en survie (`/gamemode`) repasse spectateur à sa prochaine connexion ou réapparition. Aucune surveillance continue.
- Seule la commande op `/maxhearts set <n>` avec n > 0 lève l'état. L'op remet ensuite lui-même les joueurs en survie ; le mod ne change aucun mode de jeu en levant l'état.
- `/maxhearts set 0` déclenche la partie terminée comme une mort.

### Hardcore

En hardcore (drapeau du monde, lu par le mod lui-même), le mod est **inactif** :
- santé max vanilla, aucune perte, pas de partie terminée gérée par le mod (la mort vanilla du hardcore s'applique) ;
- recette du Cristal de vie désactivée, usage refusé ;
- `/maxhearts set` refusée, `/maxhearts get` répond « inactif ».

## 3. Objets, recettes, tags

### Cristal de vie (`shared_max_hearts:life_crystal`)

| Propriété | Valeur |
|---|---|
| Pile | 16 (fixe dans le code) |
| Rareté | rare (nom cyan) |
| Reflet enchanté | non |
| Apparence | cristal rose |
| Usage | clic droit maintenu, durée d'utilisation de 32 ticks (comme un aliment, valeur de départ) |
| Infobulle | « Maintenir clic droit : +1 Cœur max pour toute l'équipe » |

### Recette

Fichier de datapack `data/shared_max_hearts/recipe/life_crystal.json`, modifiable ou remplaçable par datapack.

- Ingrédients : 1 pomme dorée enchantée, 4 éclats d'améthyste et 4 lingots d'or, pour 1 Cristal de vie.
- Disposition (forme) : pomme dorée enchantée au centre, éclats d'améthyste sur les côtés, lingots d'or aux coins.

```
O A O
A P A
O A O
```

En hardcore, la recette est désactivée : non fabricable et absente du livre de recettes.

### Tags

Aucun tag propre au mod.

## 4. Réglages

Aucun fichier de config. Les valeurs d'équilibrage sont des gamerules namespacées, propres au monde, réglables en jeu par un op et visibles à la création du monde. Les défauts du mod sont ceux du modpack. Une valeur hors bornes est ramenée à la borne la plus proche. Aucune gamerule n'active ou ne désactive le mod : pour cela, on retire le mod.

| Gamerule | Défaut | Bornes | Sens |
|---|---|---|---|
| `shared_max_hearts:max_hearts` | 20 | 1 à 40 | plafond, et valeur de départ d'un nouveau monde (demi-cœurs) |
| `shared_max_hearts:death_loss_peaceful` | 1 | 0 à 40 | perte par mort en paisible (0 = mort sans perte) |
| `shared_max_hearts:death_loss_easy` | 1 | 0 à 40 | perte en facile |
| `shared_max_hearts:death_loss_normal` | 2 | 0 à 40 | perte en normal |
| `shared_max_hearts:death_loss_hard` | 4 | 0 à 40 | perte en difficile |

Changement en cours de partie (effet immédiat, sans rattrapage) :
- `max_hearts` baissé sous la valeur actuelle : celle-ci est ramenée au nouveau plafond, avec la règle de santé d'une baisse ordinaire (pas de message de mort, pas de fin de partie puisque le plafond vaut au moins 1).
- `max_hearts` relevé : la valeur actuelle ne change pas. Le refus du Cristal suit le nouveau plafond.
- `death_loss_*` : s'applique à la prochaine mort.

Datapack : la recette du Cristal de vie (section 3). Fixe dans le code : la pile de 16 et le départ égal au plafond.

### Commandes

| Commande | Permission | Effet |
|---|---|---|
| `/maxhearts get` | tous | affiche la valeur actuelle et le plafond, et l'état de partie terminée le cas échéant |
| `/maxhearts set <demi-cœurs>` | op (niveau 2) | fixe la valeur. Au-dessus du plafond : refus avec un message. `> 0` lève la partie terminée. `0` la déclenche. |

En hardcore, `set` est refusée et `get` répond « inactif ».

## 5. Retour au joueur

Le mod est **requis côté client et côté serveur**. Un client sans le mod est refusé à la connexion avec un message clair. Aucun HUD n'est ajouté : la barre de cœurs vanilla montre le plafond. Aucun son. Les valeurs s'affichent en cœurs, une décimale au plus (ex. 7,5).

| Événement | Canal | Destinataire | Texte (fr_fr) |
|---|---|---|---|
| Mort avec perte | chat | toute l'équipe | « Alex est mort : Cœurs max 8 → 7 » |
| Mort avec perte | ligne ajoutée à l'écran de mort | le mort | « Cœurs max : 7 (−1) » |
| Cristal utilisé | chat | toute l'équipe | « Alex a utilisé un Cristal de vie : Cœurs max 7 → 8 » |
| Cristal refusé au plafond | barre d'action | l'utilisateur | « Cœurs max déjà au plafond » |
| Cristal refusé en hardcore | barre d'action | l'utilisateur | « Le Cristal de vie est inactif en hardcore » |
| Partie terminée | titre + sous-titre | tous | « Partie terminée » / « Les Cœurs max sont tombés à 0 » |
| Partie terminée | chat | tous | « Partie terminée : les Cœurs max sont tombés à 0 » |
| Connexion pendant la partie terminée | titre + sous-titre | le joueur | réaffichage du titre de fin |
| `/maxhearts get` | retour de commande | l'appelant | « Cœurs max : 7,5 / 10 » ; « Cœurs max : 0 / 10 (partie terminée) » ; en hardcore « Cœurs max : inactif en hardcore » |
| `/maxhearts set` accepté | retour de commande | l'appelant | « Cœurs max fixés à 8 » (+ « partie terminée levée » ou « partie terminée » selon le cas) |
| `/maxhearts set` refusé | retour de commande | l'appelant | « Valeur au-dessus du plafond (10) » ; en hardcore « Commande inactive en hardcore » |

Une mort sans perte (perte réglée à 0) ne produit aucun message de Cœurs max.

Localisation : le mod livre `en_us` (source et repli) et `fr_fr`. Tous les textes ci-dessus, infobulles et retours de commandes compris, passent par des clés de traduction (préfixe `shared_max_hearts.`). Le texte anglais est la traduction directe du français.

## 6. Approche technique

Fabric API + quelques mixins. Points d'accroche connus sur 26.3 :

- **Stockage de la valeur** : un `AttachmentType<Integer>` (demi-cœurs) persistant sur `GlobalAttachments` (`MinecraftServer#globalAttachments()`), synchronisé à tous les clients pour l'écran de mort. L'état de partie terminée est un second champ (ou un record immuable `{valeur, terminée}`). Les valeurs d'attachment sont immuables et modifiées par `setAttached` / `modifyAttached`.
  - À vérifier : persistance et synchro de `GlobalAttachments`. Repli : attachment sur le `ServerLevel` de l'Overworld, ou `SavedData` vanilla avec un payload de synchro maison.
- **Application aux joueurs** : écrire la valeur de base de `minecraft:max_health` (`getAttribute(Attributes.MAX_HEALTH).setBaseValue(valeur)`), qui survit au respawn depuis 1.21. Réappliquer quand même à `ServerPlayerEvents.JOIN`, à `ServerPlayerEvents.AFTER_RESPAWN` et à chaque changement de la valeur, pour tous les joueurs connectés. Le client reçoit l'attribut par la synchro vanilla.
  - À vérifier : le recalage de la santé courante quand le max baisse. S'il n'est pas automatique, appeler `setHealth(min(santé, max))`.
- **Perte** : `ServerLivingEntityEvents.AFTER_DEATH` filtré sur `ServerPlayer`. Cet événement n'est pas déclenché quand un totem sauve le joueur. Lire la difficulté courante et la gamerule `death_loss_*` correspondante, décrémenter avec un plancher à 0, puis réappliquer et envoyer les messages.
- **Partie terminée** : à 0, `setGameMode(GameType.SPECTATOR)` sur chaque joueur connecté vivant, au `AFTER_RESPAWN` pour le mort, et au `JOIN` pour les retardataires. Même contrôle au `AFTER_RESPAWN` et au `JOIN` pour un joueur remis en survie par un op.
- **Hardcore** : lire le drapeau du monde (`MinecraftServer#isHardcore()` supposé, à vérifier dans les sources 26.3) et court-circuiter tout le reste. La recette porte une condition de chargement ou est filtrée à l'exécution. Le code est dupliqué dans chaque mod maison, sans contrat commun.
- **Cristal de vie** : objet avec un composant `consumable` (ou une sous-classe d'`Item` avec `use` + `finishUsingItem`). La vérification du plafond se fait au début de l'usage (refus sans animation) et de nouveau à la fin (course en multi).
- **Écran de mort** : mixin client sur `DeathScreen` pour ajouter la ligne « Cœurs max : x (−y) ». Le client lit la valeur synchronisée ; la perte affichée vient d'un payload envoyé au mort ou de la valeur avant/après.
- **Gamerules** : enregistrées par l'API de gamerules de Fabric, catégorie « joueur ». Un écouteur de changement sur `max_hearts` applique la règle de baisse.
- **Client requis** : refus à la connexion d'un client sans le mod (vérification de canal réseau ou de version du mod).

Références d'implémentation (s'inspirer, ne pas copier : licences ARR) : Hardcore Lite (spectateur à 0, réapplication au clonage), LifeSteal (`setBaseValue`).

## 7. Critères d'acceptation

1. Nouveau monde en normal : `/maxhearts get` répond 10 / 10 et la barre montre 10 cœurs.
2. En normal, un joueur meurt : la valeur passe à 9, le chat de tous affiche « … Cœurs max 10 → 9 », l'écran de mort montre « Cœurs max : 9 (−1) », le joueur réapparaît avec 9 cœurs pleins.
3. En facile, une mort retire un demi-cœur (9 → 8,5). En difficile, deux cœurs. En paisible, un demi-cœur.
4. Un joueur tenant un totem reçoit un coup fatal : le totem se déclenche, la valeur ne change pas.
5. `keepInventory` activé : une mort retire quand même des Cœurs max.
6. Multi : A meurt pendant que B est à 10 cœurs de santé courante ; le plafond de B passe à 9 et sa santé à 9, sans dégâts ni animation de coup.
7. Un joueur hors ligne pendant deux morts se connecte et voit le plafond réduit.
8. Fabrication : 1 pomme dorée enchantée, 4 éclats d'améthyste et 4 lingots d'or dans la disposition donnent 1 Cristal de vie. Les Cristaux s'empilent par 16.
9. À 8 : utiliser un Cristal fait passer toute l'équipe à 9 et affiche le message à tous. À 10 : refus en barre d'action, Cristal conservé. À 9,5 : la valeur passe à 10 et le Cristal est consommé.
10. Une mort qui fait tomber la valeur à 0 : titre « Partie terminée » à tous, tous en spectateur, monde conservé. Un joueur qui se connecte ensuite revoit le titre et devient spectateur.
11. Partie terminée, un op fait `/gamemode survival` sur un joueur ; à sa reconnexion, le joueur est de nouveau spectateur.
12. Partie terminée, `/maxhearts set 4` : l'état est levé, la valeur vaut 2 cœurs, les joueurs restent spectateurs jusqu'à ce que l'op les remette en survie. Ensuite, ils ont 2 cœurs.
13. `/maxhearts set 30` avec un plafond à 20 : refus avec un message. `/maxhearts set 0` : partie terminée.
14. Un non-op ne peut pas faire `/maxhearts set`.
15. Gamerule `max_hearts` passée de 20 à 12 avec une valeur à 16 : la valeur passe à 12. Repassée à 20 : la valeur reste 12.
16. Gamerule `death_loss_normal` à 0 : une mort en normal ne retire rien et n'affiche aucun message de Cœurs max.
17. Monde hardcore : santé vanilla, pas de perte, recette du Cristal absente, usage refusé, `/maxhearts get` répond « inactif », `set` refusée.
18. Le mod seul (sans autre mod maison ni Couche d'intégration) se lance et fonctionne. Les autres mods du modpack se lancent sans lui.
19. Client sans le mod : refusé à la connexion avec un message clair.
20. Client en anglais : tous les textes sont en anglais, sans clé brute visible.

## 8. Hors périmètre et réglages laissés au playtest

Hors périmètre :
- autres sources de Cristaux de vie (coffres, Chefs, boss vanilla, découverte, distance, progrès, commerce) : écartées. L'échange des Jalons en double ne donne pas de Cristal. Les Chefs et les coffres donnent au plus l'ingrédient, la pomme dorée enchantée, et ces réglages relèvent d'autres mods et de la Couche d'intégration ;
- don de cœurs entre joueurs et réanimation par un coéquipier ;
- équipes du scoreboard, plusieurs équipes dans un même monde ;
- HUD supplémentaire et sons ;
- remise en survie automatique quand la partie terminée est levée.

Laissé au playtest (valeurs de départ ci-dessus) :
- les pertes par difficulté et le plafond ;
- le coût de la recette du Cristal et la rareté réelle des pommes dorées enchantées (cible 3 à 4 Cristaux par partie) ;
- la durée d'utilisation du Cristal.

## 9. Dépôt

- Dépôt GitHub public `frequin/shared-max-hearts`, licence MIT.
- Squelette calqué sur `frequin/adventurers-compass` : branche par défaut `fabric-26.3`, Gradle (Fabric Loom), `README.md`, `CHANGELOG.md`, `AGENTS.md`, `GLOSSARY.md` restreint aux termes du mod (Cœurs max, Cristal de vie, Partie terminée, Équipe), `docs/`, CI `build.yml`.
- Identifiant du mod : `shared_max_hearts`.
- Le dépôt est créé au début de l'implémentation, pas avant. Cette spec y est alors copiée en `docs/spec.md`, qui fait foi ensuite. La copie de ce dépôt du modpack est alors figée.
