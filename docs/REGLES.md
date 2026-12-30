# Règles fonctionnelles

Nom affiché de l'application : **Sans rancune**, en français comme en anglais.

Référence vivante des règles appliquées par l'application ; ce fichier fait foi. Il est complété à chaque étape.

## 1. Périmètre

- Application qui **compte les points** du Papayoo, du Skyjo, du [Skull King](#12-skull-king) et, avec un [compteur](#11-compteurs), de tout autre jeu.
- Un seul téléphone pour toute la table. Android 12 minimum, puis version web installable. Fonctionne hors ligne.
- Une seule liste de joueurs et un seul historique, tous jeux confondus.
- Les sauvegardes de papayo-reloaded et de skyjobar ne sont pas reprises.

## 2. Joueurs

- Un joueur est commun à tous les jeux.
- **Nom** : obligatoire et unique. Les espaces autour sont retirés, ceux en double aussi. Les majuscules ne comptent pas, même accentuées : « Élodie » et « élodie » sont le même nom. Les accents comptent : « Lea » et « Léa » sont deux joueurs.
- **Renommer** : mêmes règles qu'à l'ajout ; un joueur peut reprendre son propre nom pour changer une majuscule. Ses parties et ses statistiques le suivent.
- Deux joueurs ne peuvent pas être fusionnés.
- **Ordre** : alphabétique, sans tenir compte des majuscules ni des accents.
- **Supprimer** : possible seulement pour un joueur qui n'a aucune partie, par exemple après une erreur d'ajout. Une partie rejointe en cours de route compte. La suppression se fait dans la modification du joueur et demande une confirmation.
- **Liste des joueurs** : icône, nom, nombre de parties et de victoires, tous jeux confondus. Toucher un joueur ouvre ses statistiques ; le crayon ouvre la modification du nom et de l'icône.
- **Classement** : une carte au-dessus de la liste l'ouvre (§ 7). Elle nomme le joueur en tête, ou les ex æquo, du classement tel qu'il s'ouvre ; si personne n'est classé, elle le dit. Elle n'apparaît que si une partie est terminée.

### Icônes

- Chaque joueur a une icône, affichée dans sa pastille partout dans l'appli : animaux, plantes et objets de Fluent Emoji (Microsoft).
- **À la création** : une icône est tirée au hasard parmi celles qu'aucun joueur n'a ; si toutes sont prises, parmi toutes. Elle peut être changée avant de valider.
- **Ensuite** : dans la modification du joueur, on en choisit une autre, même déjà prise. Toucher la pastille ouvre toutes les icônes. Recherche par nom ou mot-clé, en français ou en anglais.

## 3. Accueil

- En haut : le logo, puis le nom de l'appli. À droite, le menu ⋮ ouvre les réglages (§ 8).
- Application vide : proposition de restaurer une sauvegarde, jusqu'à « Commencer sans » ou un import réussi.
- Rappel de sauvegarde : sous « Nouvelle partie » (§ 8).
- L'accueil montre en haut la dernière partie utilisée, tous jeux confondus : en cours, avec « Reprendre » ; terminée, avec « Rejouer ».
- Le jeu se choisit à « Nouvelle partie ». Le jeu de la partie utilisée en dernier est proposé ; passer d'un jeu à l'autre ne perd aucun réglage.

### Partie en cours

- En-tête : icône et nom du jeu en bleu canard, plus grand que ceux des joueurs et séparé d'eux par un trait fin, sans zone de couleur différente.
- Joueurs en liste verticale, par ordre alphabétique, avec leur icône, leur nom en gras, une barre de progression vers la cible (Papayoo, compteur) ou la limite (Skyjo) et leur score. Pas de barre au Skull King, dans une partie jouée en nombre de manches ou, avec un compteur, terminée à la main. L'ordre alphabétique ne vaut que pour l'accueil.
- **Trois premiers** : numéro 1, 2 ou 3 sur l'icône du joueur.
  - Égalité : même numéro, puis on saute le rang suivant (1, 1, 3).
  - Partie à 2 ou 3 joueurs : seul le premier rang est indiqué.
  - Partie sans manche : aucun numéro.
- Sous le nom du jeu, si la partie est dans une série : « Réveillon · partie 3 » ; dans plusieurs séries, leurs noms seuls.
- Sous les joueurs : date de la dernière sauvegarde et fin de partie (« cible 350 », « limite 100 », « en 5 manches »).

### Dernière partie terminée

- Même en-tête et même ligne de séries que pour une partie en cours, puis l'icône couronnée du ou des gagnants et « Paul a gagné ». Les scores ne sont pas affichés.
- Dessous : la date et la fin de partie.
- **Rejouer** (§ 4), et **Détails**, qui ouvre la partie. « Nouvelle partie » reste l'action principale.

### Dernières parties

- À gauche : l'icône du jeu, sans son nom.
- Première ligne : « Camille en tête » si la partie est en cours, « Paul a gagné » si elle est terminée, « Inès et Sam ont gagné » en cas d'égalité, « Pas encore de manche » si aucune manche n'est jouée.
- À droite : « En cours », ou l'icône du ou des gagnants, avec une petite couronne.
- Dessous : la date.
- Une ligne par partie, dans une seule carte. Toucher une ligne ouvre la partie.
- **Trois parties au plus**, celles utilisées en dernier, sans celle du haut. Si celle du haut est terminée, la dernière partie en cours est toujours dans la liste, au besoin à la place de la plus ancienne ligne. Les autres sont dans l'onglet Historique, sans lien depuis l'accueil.
- **Page sans défilement** : si la place manque, seules les parties qui tiennent à l'écran sont affichées (2, 1 ou aucune). La page ne défile que si la partie du haut et « Nouvelle partie » ne tiennent pas à elles seules.

### Dates

| Ancienneté | Affichage |
|---|---|
| Le jour même | « Aujourd'hui à 14 h 05 » |
| La veille | « Hier à 22 h 40 » |
| Moins de 7 jours | « Mardi à 21 h 15 » |
| 7 jours ou plus | « Samedi 12 décembre » |
| Année précédente, 7 jours ou plus | « Samedi 12 décembre 2026 » |

## 4. Navigation

- Barre du bas : Accueil, Historique, Joueurs.

### Boutons

Les mêmes sur tous les écrans (ADR [0003](adr/0003-boutons-communs.md) et [0011](adr/0011-rejouer.md)) :

- orange, grand, sur toute la largeur : l'action principale, une seule par écran. Sur une partie terminée, « Accueil » est à sa gauche, sur la même ligne ;
- bleu canard : l'action la plus utile d'une carte ou d'un volet (« Reprendre », « Rejouer », « Terminé ») ;
- contour : les autres actions (« Dupliquer », « Terminer la partie ») ;
- rouge : ce qui supprime des données, toujours après confirmation.

### Page vide

Historique sans partie, statistiques d'un joueur sans partie (tous jeux ou jeu choisi), succès d'un joueur sans succès : une illustration, un titre, une phrase et le bouton « Nouvelle partie ».

### Choix

- Un choix sélectionné est en bleu canard : fond pâle et contour. Jamais en orange, réservé à l'action principale, au donneur, à « Partie terminée » et à la ligne de cible.
- **Désigner un joueur** (qui a fermé, qui a ramassé ou joué une carte, mode « Détail ») : une case par joueur, avec son icône et son nom, coupé s'il est trop long. En mode « Détail », ses points sont sous son nom.

### Saisie des nombres

Points de fin de manche (Papayoo, mode « Total », et Skyjo), mises, plis et bonus du Skull King, et paris du Papayoo (début de manche et correction) :

- la touche Entrée (« Suivant ») passe à la case du joueur suivant, dans l'ordre de l'écran, même si elle est déjà remplie ; son contenu est alors sélectionné, et taper le remplace. Pour les paris, seuls les joueurs qui parient ont une case ;
- sur la dernière case, elle ferme le clavier, sans valider la manche ;
- sur une case vide où un score est proposé (Papayoo), elle valide ce score. Arriver sur la case ne suffit pas.

Nombre refusé (pari du début de manche, points d'une variante) : hors limites ou vide, la case passe en rouge et dit ce qui est attendu (« Un nombre de 0 à 250 »). Le bouton « Manche jouée : saisir les points », « Terminé » ou « Enregistrer les changements » est bloqué jusqu'à la correction ; le dernier nombre accepté est gardé.

Manche impossible à valider : le bouton est grisé et un message dit pourquoi juste au-dessus, dans tous les jeux.

- Ce qui manque, en gris, avec le nom des joueurs : « Il manque le score de Sam et Léa. », « Il manque qui a fermé. » (Skyjo), « Il manque les points de Léa. » (Papayoo, mode « Total »).
- Ce qui est faux, en rouge : « Le score de Paul doit être entre −17 et 142. »
- Au Papayoo, les points restant à attribuer sont en haut de l'écran (« Reste : 58 », ou en rouge « 12 points de trop »), et les cartes non attribuées dans la carte du mode « Détail ».

### Fenêtre à une seule case

Cible ou limite libre, nom d'un nouveau joueur ou d'une série : le clavier s'ouvre avec la fenêtre, un nombre déjà rempli est sélectionné (taper le remplace), et Entrée fait comme le bouton. Un nombre refusé garde la fenêtre ouverte. Dans certains navigateurs de téléphone, il faut toucher la case pour ouvrir le clavier.

### Zones d'appui, cartes et textes

- Tout ce qui se touche fait au moins 48 dp de haut.
- Cartes : mêmes arrondis, marges et titres, pour les nouvelles pages et celles que l'on modifie (ADR [0013](adr/0013-pages-homogenes.md)).
- Dans les textes français de l'app et du guide : « app », jamais « appli » ni « application ».

### Enregistrement impossible

Valider ou corriger une manche, modifier une partie : si l'enregistrement échoue, l'écran reste ouvert avec toute la saisie et affiche « Enregistrement impossible. Réessayer. » au-dessus du bouton, qui permet un nouvel essai.

Autres actions (créer, copier, terminer, reprendre ou supprimer une partie, supprimer une manche, séries, thème…) : si l'une échoue, « Action impossible. Réessayer. » s'affiche en bas de l'écran, et rien n'est modifié. Même message si la saisie en cours n'a pas pu être gardée au fil de la frappe : elle reste à l'écran.

Nom d'un joueur ou d'une série : la fenêtre reste ouverte et affiche « Enregistrement impossible. Réessayer. »

### Historique

Toutes les parties, tous jeux confondus, de la dernière utilisée à la plus ancienne, groupées par mois. L'année n'est écrite que si ce n'est pas l'année en cours.

- **Séries** : les parties d'une série sont réunies dans une carte à son nom, à la date de la dernière utilisée, avec leur nombre et le joueur en tête du cumul. Toucher son titre ouvre la série. Une partie de plusieurs séries apparaît dans chacune.
- **Recherche** par nom de joueur, de série ou de compteur, sans tenir compte des majuscules ni des accents. Plusieurs mots : la partie doit les contenir tous. Un joueur parti en cours de partie compte aussi.
- **Icônes des jeux** : toucher une icône ne montre que ce jeu, ou tous les compteurs ; la toucher de nouveau montre tous les jeux.
- **Toutes / En cours / Terminées**. Les filtres et la recherche s'ajoutent.
- **Une partie** : icône du jeu, « Paul a gagné » ou « Camille en tête », joueurs et manches, date, puis « En cours » ou l'icône couronnée du gagnant.
- **Toucher une partie** déplie son détail : un joueur par ligne dans l'ordre du classement, avec sa barre vers la limite ou la cible et son score, puis fin de partie, variantes et boutons. Une seule partie est dépliée à la fois.
- **Boutons** : « Rejouer » (partie terminée, plus bas) et « Détails », qui ouvre la partie, si elle est terminée ; « Ouvrir » si elle est en cours. Dans les deux cas, « Dupliquer » et le choix de ses séries.
- « Dupliquer » suit les règles de chaque jeu, puis ouvre la copie.

### Partie en cours

Même disposition pour tous les jeux :

- **Manche suivante** (« Lancer la manche », « Saisir la manche ») : en haut, sous le titre, avant le classement. À sa gauche, dès la première manche jouée, « Manche 4 / Corriger » ouvre la correction de la dernière. Dessous, le donneur (Papayoo), qui commence (Skyjo), ou les cartes, le donneur et qui commence (Skull King). Le bouton défile avec la page.
- Puis le classement, le graphe et le tableau des manches ; « Terminer la partie » et « Dupliquer » sont en bas, dès la première manche jouée.
- **Graphe de progression** : il occupe toute la largeur de sa carte. Le score de la cible ou de la limite est écrit au-dessus de sa ligne. Par défaut, le haut du graphe est 10 % au-dessus du plus haut score ; « Voir la cible » ou « Voir la limite » l'étend. À partir de 80 % de la cible ou de la limite, elle est toujours visible.

### Corriger ou supprimer une manche

Seulement la dernière, avec les mêmes gestes pour tous les jeux :

- **Corriger** : « Manche 4 / Corriger » en haut d'une partie en cours, ou un appui sur la dernière ligne du tableau des manches. Sur une partie terminée, seul le tableau le permet, et l'indique : « Toucher la dernière manche pour la corriger ou la supprimer ».
- **Supprimer** : « Supprimer la manche 4 », en rouge sous « Valider la manche », sur la page de correction. Une confirmation est demandée, puis la partie s'affiche de nouveau.

### En-tête des pages

Même en-tête pour toutes les pages qui ont un retour : flèche alignée sur le bord des cartes, icône éventuelle, titre de même taille partout, ligne d'information, puis au plus un stylo dans un rond, à droite. Un titre trop long passe sur deux lignes.

En haut d'une partie :

- **Icône du jeu, avec un « ? »** : la toucher, n'importe où, ouvre le rappel des règles.
- **« Partie du 20 déc. »**, sur une ligne, puis les manches jouées et la fin de partie (« 4 manches · limite 100 »).
- **Stylo** : modifie la partie ; absent si elle est terminée, et au Skull King.

### Partie terminée

Mêmes boutons pour tous les jeux, sous le classement :

- **Accueil** : revient à l'accueil, d'où que la partie ait été ouverte. Retour quitte ensuite l'application, comme depuis l'accueil.
- **Rejouer** : ouvre « Nouvelle partie » avec ce jeu, les joueurs, les réglages et les séries de cette partie (« Mêmes réglages »), même si une autre a été jouée depuis.
- **Statistiques** : compare les joueurs de la partie (§ 7).
- **Reprendre** (ou « Jouer une manche de départage » au Skull King) et **Dupliquer** : selon les règles de chaque jeu.

Les succès obtenus à cette partie (§ 7) sont dans le classement et dans une carte sous les boutons.

### Supprimer une partie

- « Supprimer la partie », en rouge, en bas de l'écran de la partie, pour tous les jeux et après confirmation. Pas de suppression depuis l'historique.
- La partie, ses manches et ses statistiques sont effacées ; les joueurs restent.
- **Partie dupliquée** : ses manches restent comptées une seule fois. Celles que la partie supprimée avait jouées comptent dans sa plus ancienne copie qui les a encore ; cette copie prend sa place pour les autres copies.

## 5. Papayoo

### Distribution

| Joueurs | Cartes retirées | Cartes par joueur | Écart |
|---|---|---|---|
| 3 | aucune | 20 | 5 |
| 4 | aucune | 15 | 5 |
| 5 | aucune | 12 | 4 |
| 6 | aucune | 10 | 3 |
| 7 | les quatre « 1 » des couleurs | 8 | 3 |
| 8 | les quatre « 1 » des couleurs | 7 | 3 |

- Le premier donneur est choisi à chaque partie : il est obligatoire.
- La distribution tourne ensuite dans le sens horaire (par défaut) ou anti-horaire.
- Sans la variante « Écart tournant », l'écart se donne au voisin de gauche.

### Nouvelle partie

- **Dernière partie** (choisi d'avance) : joueurs dans l'ordre autour de la table, sens, cible et variantes de la partie de Papayoo utilisée en dernier, tels qu'ils étaient à la fin.
- **Réglages vierges** : aucun joueur, sens horaire, cible 350, aucune variante.
- Dans les deux cas, le premier donneur reste à choisir.
- Chaque point de départ garde ses changements quand on passe de l'un à l'autre.
- **Ce qui manque** : tant qu'aucun donneur n'est choisi, « Qui distribue en premier ? » s'affiche en couleur au-dessus des joueurs, entourés d'un pointillé. Le bouton du bas dit ce qui manque (« Choisir les joueurs », « Choisir qui distribue ») et ouvre le choix ; il devient ensuite « Commencer la partie ».
- Sans aucune partie de Papayoo, le choix n'est pas affiché et les réglages sont vierges.

### Points d'une manche

- Les Payoos (1 à 20) valent leur nombre de points ; le Papayoo (7 de la couleur tirée au dé) vaut 40.
- Une manche vaut toujours 250 points de plis : la saisie n'est validée que si le total fait 250.
- La couleur du Papayoo est facultative.
- Qui a ramassé le Papayoo est facultatif en saisie rapide, sauf avec la variante « Vengeance ». S'il est indiqué, ce joueur doit avoir au moins 40 points.
- Qui a joué le Papayoo n'est demandé, et obligatoire, qu'avec la variante « Vengeance ».
- Qui a ramassé le Payoo 1 est obligatoire avec la variante « Payoo 1 bonus ». Ce joueur doit avoir au moins 1 point.
- Même joueur désigné pour le Papayoo et le Payoo 1 : au moins 41 points, 40 + 1. Une manche déjà enregistrée ou importée avec 40 points garde son score ; la corriger demande de le rectifier.

### Fin de partie

- La partie s'arrête dès qu'un joueur atteint ou dépasse la cible ; le plus petit score gagne.
- Ex æquo : ils partagent la place, la suivante est sautée (1, 1, 3).
- Quand la partie se termine, l'écran remonte en haut pour montrer le gagnant. Dans le classement, une petite couronne marque l'icône du ou des gagnants.
- Une partie peut être déclarée terminée avant la cible : le classement est celui du moment.
- Une partie terminée peut être **reprise** :
  - arrêtée avant la cible, elle reprend telle quelle ;
  - cible atteinte, on en choisit une nouvelle, au-dessus de tous les scores.
- Une partie peut être **dupliquée** : la copie reprend toutes les manches et tous les changements, avec une cible à choisir. Ses manches reprises ne comptent qu'une fois dans les statistiques.

### Variantes

Un interrupteur général les désactive toutes. Avec « Dernière partie », les réactiver reprend les derniers réglages utilisés.

#### Grand Chelem

Un joueur ramasse tous les Payoos et le Papayoo : il marque 0, chacun des autres 250. Avec « Payoo 1 bonus », il garde son −10.

#### Payoo 1 bonus

Le 1 garde sa valeur (+1) et donne en plus −10 à qui le ramasse.

#### Pari

- Facultatif, par joueur et par manche : on annonce ses points de plis au début de la manche.
- Annonce juste : l'annonce compte en négatif. Une annonce de 0 réussie rapporte −0, donc rien.
- Annonce ratée : pénalité ajoutée au score, choisie à la création de la partie :
  - égale à l'annonce ;
  - ou fixe, paramétrable de 0 à 250 (20 par défaut ; 0 = pas de pénalité).
- Le pari est jugé sur les points de plis, avant le bonus du Payoo 1.
- Pendant un Grand Chelem, il est jugé sur les points réellement ramassés, avant le remplacement par 0 / 250.
- Une annonce doit être comprise entre 0 et 250.
- Les paris de la dernière manche peuvent être corrigés : ajoutés, modifiés ou retirés.

#### Écart tournant

- **Gauche ↔ droite** : gauche, droite, gauche… (jamais en face). En option, le cycle devient gauche, droite, manche sans écart.
- **Rotation progressive** : gauche, gauche +1, gauche +2… jusqu'au voisin de droite, puis une manche sans écart.

#### Score exact

Tomber pile sur la cible divise le score par deux (arrondi inférieur) ; la partie continue, sauf si un autre joueur atteint ou dépasse la cible à la même manche. Cible 350 : Camille tombe à 350 et passe à 175, Paul est à 372, la partie s'arrête.

**Affichage** : dans la saisie, sous le nom du joueur, dès que la manche est complète et avant de la valider : « Score exact : 350 → 175 ». Dans le tableau, une ligne sous la manche : « Camille : Score exact, 350 → 175 ». Une manche corrigée garde sa cible, donc son Score exact.

#### Vengeance

Un joueur qui a reçu le Papayoo peut le rendre à celui qui le lui a donné, à une manche suivante : ce dernier prend alors des points de plus.

- **Donner** : jouer le Papayoo dans un pli ramassé par un autre. Un Papayoo gardé (joué et ramassé par le même) ne change rien : les vengeances en attente restent possibles.
- **Points** : de 1 à 250 par Papayoo rendu, 20 par défaut. Si le réglage change en cours de partie, c'est celui de la manche où la vengeance est prise qui compte.
- Possible jusqu'à la fin de la partie, une seule fois par Papayoo reçu. Une vengeance ne peut pas être vengée ; un nouveau Papayoo donné ensuite, si.
- **Plusieurs Papayoos reçus du même joueur** : vengés tous d'un coup, dès le premier rendu. Camille en a donné deux à Sam ; Sam lui en rend un : +40.
- **Ordre des règles** : les plis font toujours 250, les points de vengeance s'ajoutent en dernier.
  - Pari : jugé sans eux. Annonce de 60, 60 points de plis, vengeance subie : 60 − 60 + 20 = 20.
  - Grand Chelem : la vengeance compte. Son auteur, à qui le Papayoo est rendu, marque 0 + 20 = 20 ; les autres, 250.
  - Score exact et fin à la cible : vérifiés après. 270 + 60 + 20 = 350, pile sur la cible : 175.
- **Départ** de l'un des deux joueurs : la vengeance est effacée, même s'il revient.
- **Variante activée en cours de partie** : seuls comptent les Papayoos donnés ensuite. La désactiver efface les vengeances en attente.
- Corriger ou supprimer la dernière manche recalcule les vengeances. Une partie dupliquée ou reprise garde celles en attente.
- **Affichage** : « Vengeances possibles », en haut d'une partie en cours, dit qui peut se venger de qui et pour combien de points ; rien s'il n'y en a pas. Dans le tableau, une ligne sous la manche : « Camille se venge de Sam : +20 ».

### Saisie et correction

- Le début de manche (couleur du Papayoo, paris) est enregistré au fil de la saisie ; il est effacé quand la manche est validée.
- La fin de manche est aussi enregistrée au fil de la saisie, dans les deux modes : on la retrouve en revenant sur l'écran, même après la fermeture de l'appli. Elle est effacée quand la manche est validée. Une correction non validée n'est pas gardée : la manche enregistrée reste intacte.
- Fin de manche, deux modes :
  - saisie rapide : points des plis de chacun (chiffres seulement, clavier numérique) ;
  - saisie détaillée : Payoos et Papayoo cochés par joueur ;
  - avec « Vengeance », dans les deux modes : qui a joué le Papayoo, choisi par son icône (et qui l'a ramassé, en saisie rapide). Le même joueur deux fois : Papayoo gardé. Une vengeance est annoncée dès que les deux sont désignés.
- **Points restants** : un compteur au-dessus de la saisie part de 250 et descend jusqu'à 0 (« Reste : 177 »). Il reste visible quand l'écran défile. En cas de dépassement : « 12 points de trop ».
- **Dernier score** (saisie rapide) : quand il ne manque qu'un joueur, les points restants sont proposés dans sa case, au contour pointillé, avec « Score à valider » sous son nom. Un appui sur la case ou sur le ✓ à côté, ou Entrée dans la case, les valide. Si les 250 points sont atteints et que plusieurs cases sont vides, 0 est proposé dans chacune. Rien n'est rempli sans l'une de ces actions, et rien n'est proposé en cas de dépassement.
- Seule la **dernière manche** peut être corrigée (points, détenteurs, paris) ou supprimée. Une manche corrigée garde ses règles et sa cible.
- Supprimer la dernière manche supprime aussi un changement de paramètres prévu après elle : la cible, les joueurs et les variantes redeviennent ceux d'avant. Le début de la manche commencée est gardé, sans les paris si la variante Pari n'est plus active ; il est effacé si un joueur qui a parié n'est plus dans la partie.

### Rappel des règles

Icône du jeu, avec un « ? », en haut de l'écran de la partie, même terminée. Elle rappelle les règles de la **prochaine manche**, donc à jour si la partie a été modifiée.

- **Règles de base** :
  - points des cartes et total d'une manche ;
  - score cible ;
  - cartes retirées : les quatre « 1 » des couleurs, seulement à 7 ou 8 joueurs ;
  - écart : « Manche 4 : 4 cartes à donner, gauche +3 », ou « Manche 5 : pas d'écart ». Partie terminée : le nombre de cartes sans la manche, et « à gauche » si l'écart ne tourne pas.
- **Variantes** : après un trait et le titre « Variantes », seulement celles qui sont actives, avec leurs réglages (pénalité du Pari, cycle de l'Écart tournant, points de la Vengeance). Avec « Payoo 1 bonus », le Grand Chelem précise que le −10 est gardé. Sans variante, ni trait ni titre.

### Modifier une partie en cours

Bouton ✎ de l'écran de la partie (pas sur une partie terminée : elle se reprend d'abord). La modification vaut **à partir de la prochaine manche** ; une manche terminée garde toujours ses règles, y compris si on la corrige.

- **Cible** : 250, 350, 500 ou « Autre… », comme dans « Nouvelle partie ». Elle est au-dessus du plus haut score des joueurs présents ensuite (scores d'arrivée compris) ; une cible déjà atteinte est refusée, et la plus petite possible s'affiche en rouge. Elle peut changer pendant une manche commencée sans effacer son début.
- **Variantes** : peuvent changer même pendant une manche commencée (couleur du Papayoo ou paris saisis) ; elles s'appliquent alors à cette manche. Son début est gardé, sans les paris si ceux-ci sont désactivés.
- **Joueurs** (de 3 à 8) :
  - **arrivée** : le joueur démarre avec un score d'arrivée, proposé à la moyenne des scores des joueurs présents (arrondie à l'entier le plus proche) et modifiable. Ce score n'est pas une manche : il ne compte pas dans ses statistiques ;
  - **départ** : ses manches restent dans le tableau, le graphe et ses statistiques ; il sort du classement (affiché à part, avec son score au départ) ;
  - **retour** d'un joueur parti : il reçoit un nouveau score d'arrivée, comme un nouveau joueur ;
  - **ordre autour de la table** : modifiable ; l'écart et la rotation du donneur suivent le nouvel ordre.
- **Donneur et sens** : on choisit le donneur de la prochaine manche et le sens de rotation ; les donneurs des manches jouées ne changent pas.
- **Cycle de l'écart** : il repart du début quand la rotation de l'écart ou le nombre de joueurs change ; sinon il continue.
- **Manche commencée** : changer les joueurs, leur ordre, le donneur ou le sens efface ce qui est saisi (couleur du Papayoo, paris, points), après confirmation ; changer les variantes ou la cible le garde.
- **Trace** : une ligne dans le tableau des manches, avant la manche concernée (ex. « Avant la manche 5 : cible 350 → 500 ; Léa arrive (212 pts) »).
- Deux modifications avant la même manche n'en font qu'une ; revenir aux paramètres d'avant la supprime.
- Une partie dupliquée garde les changements de l'originale.

## 6. Skyjo

De 2 à 8 joueurs.

### Modes prêts à jouer

| Mode | Fin de partie | Variantes |
|---|---|---|
| Classique | 100 points | Aucune |
| Skyjobar | 100 points | Toutes sauf Survie, Double défausse et Moi d'abord |
| Survie | 100 points, 15 manches maximum | Toutes sauf Double défausse et Moi d'abord |

Tout mode peut être modifié avant de lancer la partie.

Un mode modifié à la main s'affiche « Personnalisé » ; il retrouve son nom si on revient à ses réglages.

### Nouvelle partie

- **Dernière partie** (choisi d'avance) : joueurs dans l'ordre autour de la table, fin de partie et variantes de la partie de Skyjo utilisée en dernier, tels qu'ils étaient à la fin.
- **Réglages vierges** : aucun joueur, mode Classique, sans variante ; les trois modes sont à portée de main.
- Tant qu'il manque des joueurs, le bouton du bas est « Choisir les joueurs ».
- Pas de donneur : avant chaque manche, l'application rappelle que la plus haute somme des deux cartes révélées commence.

### Fin de partie

Au choix à la création :

- **Limite de points** : 100 par défaut, réglable par multiples de 10. Un nombre maximum de manches peut être ajouté en option.
- **Nombre de manches** : 5 par défaut, pas de limite de points. Sauvetage et Survie sont désactivés, Paliers reste disponible.

Avec une limite de points et sans Survie, la partie s'arrête dès qu'un total atteint ou dépasse la limite, après application du Sauvetage.

La partie peut aussi être arrêtée à tout moment ; le classement est alors celui du moment.

Le plus petit total gagne. Les ex æquo partagent leur place et la suivante est sautée (1, 1, 3).

### Calcul d'une manche

Pour chaque manche, on saisit le score de chaque joueur en jeu (un total, sans le détail des cartes) et le joueur qui a fermé. Les étapes s'appliquent dans cet ordre :

1. **Fermeture** : voir « Variantes calculées par l'app ».
2. **Kit de secours** : attribué d'après les scores obtenus à l'étape 1.
3. **Cumul** : le score de l'étape 1 est ajouté au total.
4. **Correction du total** : Sauvetage ou Palier, une seule correction, sans enchaînement.
5. **Survie** : élimination des joueurs dont le total dépasse la limite.
6. **Fin de partie** : vérification et classement.

Un score saisi hors de l'intervalle −17 à 142 est impossible avec 12 cartes : l'application refuse la manche. Le contrôle porte sur le score avant bonus ou doublement.

### Variantes calculées par l'app

Chaque variante s'active séparément.

#### Fermeture et Coup double

- Le fermeur réussit s'il a **strictement** le plus petit score de la manche. Une égalité est un échec.
- Échec : son score est doublé s'il est positif. Un score nul ou négatif ne change pas (règle officielle, toujours active).
- Réussite, avec la variante **Coup double** : −5 points.

#### Sauvetage

Un total **exactement égal à la limite** est divisé par deux (100 → 50). Il ne déclenche pas de palier.

Il vaut à chaque manche, même si le total n'a pas bougé : un joueur resté à 100 grâce à Survie, Sauvetage activé ensuite, fait 0 et passe à 50.

#### Paliers

- Un total exactement égal à un multiple de 25, positif et inférieur à la limite, donne un bonus : 25, 50, 75 pour une limite de 100.
- En mode « nombre de manches » : tous les multiples de 25 positifs.
- Bonus réglable, −10 par défaut, de −5 à −25 par pas de 5.
- Un même palier peut resservir. Une manche qui laisse le total inchangé ne le déclenche pas.

#### Survie

- Un joueur dont le total **dépasse** la limite est éliminé. À la limite exacte, il reste en jeu.
- La partie s'arrête quand il reste un seul joueur, quand tous les derniers joueurs sont éliminés dans la même manche, ou au nombre maximum de manches s'il est fixé.
- Si tous les derniers joueurs sont éliminés ensemble, leur classement suit leur total final.
- **Survie prévue pour la manche suivante** (partie modifiée), puis dernière manche corrigée : si un joueur dépasse la limite, la partie s'arrête, comme sans Survie. Personne n'est éliminé, car cette manche se jouait sans Survie. Limite 100, total corrigé à 100 : la partie continue ; à 101 : elle s'arrête. On peut la reprendre avec une limite plus haute. Même règle si c'est une limite plus basse qui est prévue.
- Classement général : joueurs encore en jeu d'abord, puis éliminés, du dernier au premier sorti.

#### Kit de secours

- Va au joueur en jeu qui a le plus haut score de la manche, après doublement. En cas d'égalité, chaque ex æquo en reçoit un.
- Si ce joueur vient d'être éliminé, le kit va au plus haut score parmi les joueurs restants. Il y reste si l'éliminé revient ensuite en jeu, limite relevée : Camille éliminée à 120, kit à Paul, limite portée à 150, Paul le garde.
- Utilisable quand il le souhaite pendant la manche suivante : il prend 1 carte dans la pioche et remplace la carte de son choix, ou la refuse.
- Non utilisé, il est perdu à la fin de cette manche.
- L'application indique qui possède un kit et permet de le cocher une fois utilisé.

### Variantes rappelées, sans calcul

- **Ligne** : une ligne de cartes identiques est éliminée, même réduite à 3 cartes.
- **Suite!** : une colonne ou une ligne de 3 ou 4 cartes qui se suivent est éliminée. Ordre strict, croissant ou décroissant. Les négatifs comptent (−1, 0, 1).
- **Gambler** : une fois par manche, à la fin de son tour, chaque joueur peut imposer un chi-fu-mi à un autre. Le gagnant prend une carte du perdant contre la carte de son choix. Les cartes face cachée sont autorisées, pour prendre comme pour donner. Option « autorisé au dernier tour », désactivée par défaut.
- **Double défausse** : deux piles de défausse ; on prend et on pose sur celle de son choix. Désactivée par défaut.
- **Moi d'abord** : au début de chaque manche, les voisins de gauche et de droite de celui qui a la plus haute somme font un pierre-feuille-ciseaux. Le gagnant joue en deuxième et donne le sens de rotation. Rappelée sur l'écran de la partie avant chaque manche. Sans effet à deux joueurs en jeu, même quand une élimination n'en laisse que deux : ni l'écran de la partie ni le rappel des règles n'en parlent alors. Désactivée par défaut.

### Saisie et correction

- Seule la **dernière manche terminée** peut être corrigée ou supprimée : l'application recalcule totaux, paliers, sauvetages, kits, éliminations et fin de partie.
- La manche corrigée garde ses propres règles, même si la partie a été modifiée depuis.
- Supprimer la dernière manche annule aussi une modification prévue après elle.
- Corriger ou supprimer une manche remet les kits de secours à « non utilisé ».
- Chaque manche est enregistrée dès sa validation.
- La saisie d'une manche (scores, joueur qui a fermé) est enregistrée au fil de la saisie : on la retrouve en revenant sur l'écran, même après la fermeture de l'appli. Elle est effacée quand la manche est validée, et n'est plus proposée si un de ses joueurs n'est plus en jeu. Une correction non validée n'est pas gardée.

### Écrans

- **Nouvelle partie** : le mode se choisit directement ; « Personnalisé » s'affiche, sans mode choisi, dès qu'un réglage s'en écarte. La fin de partie et les variantes se modifient dans un volet.
- **Partie** : classement avec une barre vers la limite, à la couleur du joueur (pas de barre sans limite de points). Un éliminé affiche sa manche de sortie. Le détenteur du kit de secours a une case « Utilisé » sous son nom.
- **Rappel des règles** : icône du jeu, avec un « ? », en haut de l'écran de la partie, même terminée. Elle rappelle les règles de la prochaine manche : début de manche, fermeture, fin de partie, puis, après un trait et le titre « Variantes », seulement celles qui ont un effet, avec leurs réglages. Sans variante, ni trait ni titre.
- **Fin de manche** : qui a fermé, puis le score des cartes de chacun, de −17 à 142. Les boutons « − » et « + » ajustent le score de 1 ; descendre sous 0 donne un score négatif. Quand tout est saisi, le résultat s'affiche avec une explication par ligne : « Fermeture ratée : 9 × 2 », « Pile 100 : Sauvetage, 100 → 50 », « Palier 50 : −10 », « Reçoit le kit de secours ».
- **Rappel des règles** : l'icône du jeu, en haut d'une partie, liste les règles et les variantes en vigueur.

### Reprendre ou dupliquer

- **Reprendre** rouvre une partie terminée. **Dupliquer** crée une copie en cours, avec toutes ses manches ; l'originale ne change pas.
- Si une règle de fin est déjà remplie, il faut d'abord la repousser :
  - limite de points : une nouvelle limite, assez haute pour que la partie continue ;
  - nombre de manches : 1, 3 ou 5 manches de plus, ou une valeur libre.
- Avec Survie, un éliminé dont le total ne dépasse pas la nouvelle limite **revient en jeu**.
- Les manches reprises par une copie ne comptent qu'une fois dans les statistiques.

### Modifier une partie en cours

- On peut changer les joueurs, leur ordre, la fin de partie et les variantes. Les manches jouées gardent leurs règles : tout changement vaut **à partir de la prochaine manche**.
- **Fin de partie** : elle doit laisser la partie continuer. La limite doit dépasser tous les totaux ; avec Survie, elle peut leur être égale. Le nombre de manches doit dépasser celui des manches jouées.
- **Arrivée** d'un joueur : il démarre avec un score d'arrivée, proposé à la moyenne des totaux des joueurs en jeu (arrondie) et modifiable. Ce score ne déclenche ni palier ni sauvetage et ne compte pas dans ses statistiques.
- **Départ** : ses manches restent, il sort du classement et il est affiché à part avec son total au départ. Son kit de secours est perdu.
- **Retour** d'un joueur parti : comme une arrivée.
- **Survie** : la désactiver fait revenir tous les éliminés en jeu.
- Une ligne du tableau des manches garde la trace de chaque modification.
- Deux modifications avant la même manche n'en font qu'une ; revenir aux paramètres d'avant la supprime.
- **Manche commencée** : la saisie est gardée, sauf si un de ses joueurs n'est plus en jeu ; elle est alors effacée, après confirmation.

### Exemples de référence (limite 100)

| Total avant | Situation | Score retenu | Total après |
|---|---|---|---|
| 60 | Ferme avec 20, pas le meilleur | 40 | 100 → **50** |
| 30 | Ferme avec 5, strictement meilleur | 0 | **30** |
| 40 | Ferme avec 8, à égalité | 16 | **56** |
| 40 | Ferme avec −2, pas le meilleur | −2 | **38** |
| 63 | Ne ferme pas, fait 12 | 12 | 75 → **65** |
| 90 | Ne ferme pas, fait 11 | 11 | **101**, éliminé en Survie |

## 7. Statistiques

Toucher un joueur dans la liste ouvre ses statistiques. Le stylo modifie son nom ou son icône.

### Écran

- **Tous / Papayoo / Skyjo / Skull King**, puis chaque compteur auquel il a joué : tous les jeux, ou un seul.
- **Victoires** : part, nombre et place moyenne, sur les parties terminées. Tous jeux confondus, rien d'autre n'est additionné : les scores de deux jeux ne se comparent pas.
- **Places aux 5 dernières parties** terminées, de la plus ancienne à la plus récente, avec l'icône du jeu quand tous les jeux sont affichés.
- **Une carte par jeu joué**, à déplier : victoires, place moyenne et moyenne par manche, puis le détail et la répartition des scores (sauf pour un compteur).
- **Un seul jeu** : sa carte ne répète ni les victoires ni la place moyenne, et son détail est toujours affiché.
- **Aucune partie** dans ce choix : la [page vide](#page-vide), puis la carte « Succès ».

### Joueurs d'une partie comparés

« Statistiques », sur une partie terminée, montre côte à côte tous ceux qui y ont joué, même partis en cours :

- **Tous / Papayoo / Skyjo / Skull King**, puis les compteurs auxquels l'un d'eux a joué : d'abord le jeu de la partie.
- **Tableau** : parties terminées, victoires, part de victoires et place moyenne. La meilleure part de victoires d'abord, puis la meilleure place moyenne ; sans partie terminée, en dernier.
- **Moyenne par manche** : une carte par jeu, la meilleure d'abord : la plus basse, ou la plus haute si le plus grand total gagne.
- Toucher un joueur ouvre ses statistiques, sur le même choix de jeu.

### Classement des joueurs

Ouvert par la carte « Classement » de l'onglet Joueurs. Il porte sur tous les joueurs et sur les parties **terminées**.

- **Choix**, qui s'ajoutent : jeu (Tous, Papayoo, Skyjo, Skull King ou un compteur), période (« Toujours » ou « Année ») et tri (« % » ou « Victoires »). Il s'ouvre toujours sur Tous, Toujours et « % ».
- **Année** : les parties finies depuis le 1er janvier à 0 h, à l'heure du téléphone.
- **Être classé** : au moins 5 parties terminées, pour le jeu et la période affichés. En dessous, le joueur est à part, sans rang : « 3 parties sur 5 ». Sans aucune partie terminée dans ce choix, il n'est pas affiché.
- **Ordre** :
  - « % » : part de victoires, puis place moyenne ;
  - « Victoires » : nombre de victoires, puis part de victoires, puis place moyenne ;
  - encore à égalité : même rang, par ordre alphabétique, et le rang suivant est sauté (5, 5, 7). Les valeurs exactes comptent, pas les valeurs arrondies à l'écran.
- **Podium** : les trois premiers rangs. Des ex æquo partagent une marche, et celle qui est sautée reste vide. Pas plus de marches que de joueurs classés.
- **Tableau** : rang, icône, nom, « 38 % (9) » ou « 9 (38 %) » selon le tri, et nombre de parties. Glisser le tableau vers la gauche, ou toucher le titre de la dernière colonne, remplace le nombre de parties par la place moyenne.
- **Personne de classé** : un message le dit à la place du podium et du tableau, avec le minimum à atteindre ; les joueurs sans rang restent dessous.
- Toucher un joueur ouvre ses statistiques, sur le même choix de jeu mais toujours sur toutes les années.

### Succès

Un succès est acquis à un joueur, sur toutes ses parties. Seules les parties **terminées** avec au moins une manche jouée en donnent, même terminées à la main.

| Succès | Condition | Jeu |
|---|---|---|
| Couronnes | Gagner 1, 10, 25 parties | Tous |
| Pilier de table | Terminer 10, 50, 100 parties | Tous |
| Passe de trois | Gagner 3 parties de suite | Tous |
| Touche-à-tout | Gagner à 2 jeux différents | Tous |
| I didn't hear no bell | Gagner après avoir été dernier à la moitié de la partie, en 4 manches ou plus | Tous |
| Au buzzer | Gagner avec un seul point d'avance ; 10 au Skull King, où tous les scores sont des multiples de 10 | Tous |
| Guess who's back | Gagner juste après une dernière place | Tous |
| Je crois que je vole | Perdre plus de 3 places en une manche | Tous |
| Razzia | Ramasser les 250 points d'une manche | Papayoo |
| Mains propres | Ne ramasser aucun point à 3 manches d'une partie | Papayoo |
| Bonne poire | Ramasser 3 fois le Papayoo dans une partie, quand son détenteur est saisi | Papayoo |
| Visionnaire | Réussir un pari d'au moins 20 points | Papayoo |
| Œil pour œil | Rendre 2 Papayoos dans une partie, avec « Vengeance » | Papayoo |
| Sang-froid | Finir une manche avec des cartes sous 0 | Skyjo |
| Double tour | Réussir 2 fermetures dans une partie | Skyjo |
| Analyste | Rater une fermeture, avec un score retenu de 40 ou plus | Skyjo |
| Sniper | Tomber pile sur la limite, avec « Sauvetage » | Skyjo |
| Passager clandestin | Réussir une mise à zéro avec 8 cartes ou plus | Skull King |
| Métronome | Réussir 5 mises de suite dans une partie | Skull King |
| Pactole | Gagner 60 points de bonus ou plus en une manche | Skull King |
| Naufrage | Perdre 80 points ou plus en une manche | Skull King |

- **Paliers** : Couronnes et Pilier de table en ont trois, bronze, argent et or, montrés par une médaille en bas à droite de l'icône.
- **Date** : celle de la fin de la partie. Une correction ultérieure ne la déplace pas.
- **Jamais enregistrés** : calculés à partir de l'historique. Les parties déjà jouées comptent ; en supprimer, en corriger ou en reprendre une peut retirer un succès, sans message.
- **Ex æquo** : une première place partagée est une victoire, sauf pour « Au buzzer ». Une dernière place partagée est une dernière place, sauf si tous sont à égalité.
- **Moitié de la partie** : après 2 manches sur 4 ou 5, 3 sur 6 ou 7.
- **Places perdues** : entre les joueurs présents avant et après la manche. Une arrivée ou un départ n'en fait pas perdre.
- **Deux sortes de succès** :
  - de manche : « Je crois que je vole » et ceux propres à un jeu ;
  - de partie : les sept autres.
- **Joueur parti en cours** : il garde ses succès de manche, datés de la fin de la partie. La partie ne compte pas pour ses succès de partie : ni victoire, ni défaite, ni série interrompue.
- **Partie dupliquée** :
  - seules les manches jouées dans la copie donnent des succès de manche ;
  - elle compte dans les victoires, les parties terminées et les séries, mais un palier ainsi atteint n'arrive qu'à la partie suivante qui n'est pas une copie, même perdue ;
  - elle ne donne ni « Au buzzer », ni « I didn't hear no bell », ni « Guess who's back » ;
  - si l'originale est supprimée, sa plus ancienne copie prend sa place et compte comme elle.

Affichage :

- **Statistiques d'un joueur** : la carte « Succès » donne leur nombre (« 9 sur 21 ») et les 5 derniers obtenus, à tous les jeux quel que soit le choix. Elle ouvre la page des succès.
- **Page des succès** : ceux de tous les jeux, puis de chaque jeu. Un succès pas encore obtenu est en gris. Aucun succès : un message dit comment en obtenir, avec « Nouvelle partie », au-dessus de la liste.
- **Toucher un succès** montre sa condition et sa date, ou « Pas encore obtenu ». Avec des paliers : une ligne par palier, avec sa date ou l'avancement (« 5 / 10 »).
- **Partie terminée** : les succès qu'elle a fait obtenir sont sous le nom du joueur dans le classement (deux icônes, puis « +1 »), et dans une carte sous les boutons, avec leur condition. Si une partie fait passer deux paliers du même succès, seul le plus haut est montré.

### Ce qui compte

- Toutes les parties du joueur, en cours comprises, pour les manches ; seulement les parties **terminées** où il est encore présent pour les victoires, les places et le score final moyen. Une première place ex æquo est une victoire.
- Une victoire ou une place est datée de la **fin de la partie**. Une correction ultérieure ne la déplace pas ; une partie remise en cours puis terminée de nouveau prend la date de sa nouvelle fin.
- Une partie dupliquée puis terminée compte comme les autres pour les victoires et les places.
- Seules les manches qu'il a jouées comptent. Un score d'arrivée n'est pas une manche.
- Une manche reprise dans une partie dupliquée ne compte qu'une fois.
- La date d'une manche est celle de la dernière utilisation de sa partie.

| Statistique | Papayoo | Skyjo | Skull King |
|---|---|---|---|
| Score d'une manche | Résultat final, après Grand Chelem, bonus, paris et vengeance | Score retenu, après Coup double ou doublement, avant Sauvetage et Palier | Points de la mise et bonus |
| Moyenne, médiane, écart type, meilleure et pire manche | Oui | Oui | Oui |
| Répartition | ≤ 0, 1–20, 21–40, 41–60, 61–80, 81–120, 121 et plus | ≤ 0, 1–10, 11–20, 21–30, 31–40, 41–60, 61 et plus | −50 et moins, −40 à −10, 0–30, 40–60, 70–100, 110 et plus |

- **Papayoo** :
  - paris réussis, sur les manches où il a parié ;
  - Papayoo ramassé, en pourcentage des seules manches où son détenteur a été saisi ;
  - Papayoo donné, en pourcentage des seules manches jouées avec la variante « Vengeance » ;
  - vengeances réussies : Papayoos rendus, sur ceux reçus d'un autre joueur avec cette variante (« 2 / 5 »). Deux vengés d'un coup comptent pour deux ; celui reçu lors d'une vengeance ne compte pas ;
  - Grands Chelems ;
  - manches sans aucun point ramassé dans les plis.
- **Skyjo** :
  - fermetures réussies, sur toutes ses fermetures ;
  - kits de secours reçus, sauf après la dernière manche ; leur utilisation n'est pas comptée ;
  - paliers et sauvetages ;
  - éliminations, même suivies d'un retour en jeu.
- **Skull King** :
  - mises réussies, mises à zéro comprises, en pourcentage des manches jouées ;
  - mises à zéro réussies, sur celles tentées (« 1 / 3 ») ;
  - bonus moyen par manche, manches sans bonus comprises.

## 8. Réglages et sauvegarde

Le menu ⋮ de l'accueil ouvre le volet « Réglages » : thème, sauvegarde, « Signaler un problème », « À propos » (version, indépendance des éditeurs des jeux, licences et politique de confidentialité, [`PRIVACY.md`](../PRIVACY.md), ouverte dans le navigateur).

Une fonction qui change les données utilisées, les autorisations ou l'accès à Internet met à jour `PRIVACY.md`, en français et en anglais, avec sa date.

« Signaler un problème » : par e-mail à l'éditeur, ou sur GitHub (compte nécessaire, message public). La version de l'app et l'appareil (modèle et version d'Android, ou navigateur) sont déjà remplis ; l'utilisateur relit et envoie lui-même. Sans app pour ouvrir le lien, l'adresse e-mail s'affiche.

### Thème

Comme le téléphone (par défaut), clair ou sombre.

### Contenu d'une sauvegarde

- Un seul fichier contient tous les joueurs, tous les compteurs, toutes les parties et toutes les séries, de tous les jeux.
- Il contient aussi le début de la manche en cours : couleur du Papayoo, paris, kits de secours utilisés. Une fin de manche commencée mais pas validée n'y est pas.
- Les réglages de l'appli n'y sont pas.
- Les sauvegardes de papayo-reloaded et de skyjobar ne peuvent pas être importées.

### Sauvegarde automatique

- À chaque fin de partie, tous jeux confondus, le même fichier est réécrit. Une confirmation brève s'affiche.
- Le fichier se choisit à la première fin de partie, ou dans les réglages ; une sauvegarde y est alors faite tout de suite. « Plus tard » repose la question à la fin de partie suivante.
- Écriture impossible : proposition de choisir un autre fichier. La sauvegarde précédente n'est pas perdue.
- Écriture coupée par l'arrêt de l'application : terminée à la prochaine ouverture (Android).
- Le volet indique le nom du fichier et la date de la dernière sauvegarde automatique.
- Version web : possible dans Chrome et Edge. Après une réouverture, le navigateur peut redemander l'autorisation d'écrire dans le fichier : l'application la demande à la fin de partie.

### Sans sauvegarde automatique (Safari, Firefox)

- Une partie terminée propose « Enregistrer » sous le gagnant, tant que la dernière sauvegarde ne la contient pas. Chaque sauvegarde est un nouveau fichier téléchargé.
- Rien ne s'ouvre tout seul en fin de partie.
- Le volet l'indique et propose « Enregistrer une sauvegarde ».

### À la demande

- **Exporter** : dans un fichier, au nom proposé daté du jour. **Partager** : par mail, Drive, etc.
- **Rappel** sur l'accueil, seulement sans sauvegarde automatique, s'il y a du nouveau et que la dernière sauvegarde (ou, à défaut, la première partie) a au moins 30 jours (7 jours si l'appareil ne permet pas la sauvegarde automatique). « Plus tard » le reporte de 7 jours.

### Import

- Le fichier est vérifié en entier avant tout changement : chaque partie est rejouée avec ses règles. Fichier d'une autre appli, d'une version plus récente ou abîmé : refusé, rien n'est importé.
- Application vide : import direct. Sinon, choix :
  - **Fusionner** ajoute les parties absentes et garde les autres ;
  - **Remplacer** efface tous les joueurs, tous les compteurs et toutes les parties, puis importe.
- Les joueurs sont rapprochés par leur nom ; un joueur déjà présent garde son icône.
- Les compteurs suivent leurs propres règles ([Retrouver ses parties](#retrouver-ses-parties)). Un compteur renommé depuis la sauvegarde revient à part, sous son ancien nom.
- Une série rejoint celle de même nom et de même jeu, s'il y en a une.
- Une partie est déjà présente si elle a le même jeu, la même date de création et les mêmes joueurs aux mêmes places. Elle est alors ignorée, même si elle a avancé depuis dans l'un des deux.

## 9. Séries

Une série regroupe des parties d'un même jeu sous un nom et cumule leurs scores.

- Une partie peut être dans plusieurs séries, ou dans aucune. Deux jeux, ou deux compteurs, ne se mélangent pas : leurs points ne se comparent pas.
- Le nom est unique pour chaque jeu et chaque compteur ; les majuscules ne comptent pas.
- Le meilleur cumul est en tête : le plus petit au Papayoo et au Skyjo, le plus grand au Skull King, celui que choisit le compteur sinon. Les ex æquo partagent leur place et la suivante est sautée (1, 1, 3).
- La moyenne est le cumul divisé par le nombre de parties jouées.
- Une partie en cours ne compte qu'une fois terminée.
- Un joueur absent d'une partie terminée au moins sort du classement ; il est affiché à part avec son nombre de parties. Un joueur parti en cours de partie est compté comme absent de cette partie.
- Dupliquer une partie laisse la copie hors de ses séries : les mêmes manches compteraient deux fois.
- Supprimer une série garde ses parties. Une série sans partie disparaît.

### Choisir les séries d'une partie

- Dans « Nouvelle partie », ligne « Série » : plusieurs séries peuvent être cochées, ou aucune. « Nouvelle série » en ajoute une, créée au lancement de la partie.
- « Dernière partie » : les séries de cette partie sont cochées d'avance. « Réglages vierges » : aucune.
- Dans l'historique, sur une partie dépliée : « Ajouter à une série » ou « Modifier les séries ».

### Écran d'une série

- **Cumul** : un joueur par ligne, du premier au dernier, avec ses parties et son total. « Total / Moyenne » remplace les totaux par les moyennes ; le classement ne change pas. Les parties glissent entre les noms et les résultats, et s'ouvrent sur les dernières. Le gagnant de chaque partie est en gras.
- Joueurs absents d'une partie au moins : sous le classement, avec leur nombre de parties, et leur total ou leur moyenne.
- **Partie suivante** : réglages de la dernière partie de la série, seule cette série est cochée.
- **Parties** : numérotées dans l'ordre où elles ont commencé, la dernière en haut. Dépliées : « Détails » (terminée) ou « Ouvrir » (en cours) ouvre la partie, « Retirer » l'enlève de la série.
- **Ajouter des parties déjà jouées** : les parties du même jeu qui n'y sont pas, à cocher.
- Le stylo renomme la série. Supprimer la série, ou en retirer la seule partie, demande une confirmation.
- L'écran d'une partie montre ses séries sous le titre ; en toucher une l'ouvre.

## 10. Version web

L'application s'ouvre aussi dans un navigateur, avec les mêmes écrans, et fonctionne sans réseau après la première ouverture. Les parties restent dans ce navigateur : passer à un autre appareil se fait par une sauvegarde.

- **Installation** : proposée une fois sur l'accueil, au-dessus de « Nouvelle partie ». Ensuite, une ligne reste dans les réglages tant que l'application n'est pas installée. Rien si le navigateur ne le permet pas.
- **iPhone et iPad** : une fenêtre donne le geste à faire dans Safari. L'application installée a ses propres données : elle s'ouvre sans les parties de Safari, à reprendre par une sauvegarde.
- **Adresse d'une partie, d'une série ou d'un joueur qui n'existe pas** (supprimé, ou d'un autre navigateur) : retour à l'accueil.
- **Protection des données** : l'application demande au navigateur de ne pas les effacer. S'il refuse, un message sur l'accueil le dit une fois, dès qu'il y a une partie.
- **Nouvelle version** : bandeau en haut de l'écran, avec « Recharger ». La croix le ferme jusqu'à la prochaine ouverture. Il ne s'affiche pas sur les écrans de saisie (nouvelle partie, manche, modification), car recharger effacerait la saisie.
- L'accueil montre un seul message à la fois : l'installation, puis la protection des données, puis le rappel de sauvegarde.

## 11. Compteurs

Un compteur sert à un jeu qui n'a pas ses propres écrans : Belote, Tarot… Chacun a son nom, son icône et ses règles, et reste proposé pour les parties suivantes.

### Créer un compteur

- « Nouvelle partie » → « Compteurs », puis un compteur ou « Nouveau ». Les compteurs sont classés du dernier utilisé au plus ancien ; le premier est choisi d'avance. Sans aucun compteur, le bouton du bas en crée un.
- **Icône**, parmi celles de l'app, et **nom**, unique : les majuscules ne comptent pas ; « Papayoo », « Skyjo » et « Skull King » sont refusés. Un compteur nommé « Skull King » avant l'arrivée du jeu est gardé et se modifie comme les autres ; une ancienne sauvegarde qui en contient un reste lisible.
- **Qui gagne** : le plus grand ou le plus petit total.
- **Fin de partie**, une seule : un score, de 1 à 99 999 ; un nombre de manches, de 1 à 99 ; ou à la main. Elle est proposée à chaque partie, où elle peut être changée. « Rejouer » garde celle de la partie.
- **Valeurs de départ** : le plus grand total gagne, fin à 1000 points (10 manches si l'on choisit « Manches »), icône au hasard parmi celles qu'aucun autre compteur n'a.
- **Modifier** : le nom et l'icône changent partout, la fin vaut pour les parties suivantes. « Qui gagne » ne change plus dès qu'une partie l'utilise.
- **Supprimer** : seulement un compteur sans partie, après confirmation.

### Jouer avec un compteur

- De 2 à 8 joueurs, les mêmes pendant toute la partie.
- **Manche** : un score pour chaque joueur, de −9 999 à 9 999. Zéro se saisit ; une case vide empêche de valider.
- **Touches « − » et « + »** : elles changent le score de 1. Dans une case vide, « − » écrit le signe moins.
- Total avant et après sous le nom : « 604 → 686 ». S'ils ne tiennent pas sur une ligne, seul le nouveau : « → −20499 ».
- **Fin** : la partie s'arrête quand un joueur atteint ou dépasse le score de fin, ou après la dernière manche. Le meilleur total gagne, même si plusieurs joueurs ont dépassé. À égalité, la place est partagée et la suivante est sautée (1, 1, 3).
- « Terminer la partie » dès la première manche jouée ; sans manche, la partie se supprime.
- **Changer la fin d'une partie en cours** : possible, si la nouvelle fin laisse jouer au moins une manche. Comme au Skyjo, elle vaut à partir de la prochaine manche et une ligne du tableau des manches en garde la trace ; supprimer la manche qui la précède l'annule.
- **Reprendre ou dupliquer** : une partie arrêtée à la main garde sa fin. Si la fin est atteinte, il en faut une autre qui laisse jouer : un score au-dessus de tous les totaux, plus de manches, ou à la main.

### Exemples de référence (Camille, Paul, Julie)

| N° | Règles | Avant | Dernière manche | Après |
|---|---|---|---|---|
| 1 | Plus grand, cible 1000 | 950, 980, 400 | 60, 60, 100 | 1010, **1040**, 500 : Paul, Camille, Julie |
| 2 | Plus grand, cible 1000 | 960, 980, 600 | 60, 40, 100 | **1020**, **1020**, 700 : Camille et Paul gagnent, Julie 3e |
| 3 | Plus grand, cible 1000 | 990 (Camille) | 9, puis 10 | 999 : la partie continue ; 1000 : elle s'arrête |
| 4 | Plus petit, limite 100 | 45, 80, 60 | 10, 25, 30 | **55**, 105, 90 : Camille, Julie, Paul |
| 5 | Plus grand, 3 manches | −26, 78, −52, puis 78, −26, −52 | −52, −26, 78 | 0, **26**, −26 : Paul, Camille, Julie |
| 6 | Exemple 1 corrigé | 950, 980, 400 | 40, 10, 100 | 990, 990, 500 : la partie est de nouveau en cours |
| 7 | Exemple 1 repris | 1010, 1040, 500 | – | Score de fin : au moins 1041, ou à la main |

### Retrouver ses parties

- **Historique** : une icône pour tous les compteurs ; la recherche accepte aussi leur nom.
- **Statistiques et séries** : propres à chaque compteur. Pas de répartition des scores.
- **Classement et succès communs** : les parties comptent. Chaque compteur est un jeu différent pour « Touche-à-tout ». Pas de succès propre aux compteurs.
- **Import d'une sauvegarde** : même nom et même gagnant, c'est le même compteur, et celui de l'app garde ses réglages. Même nom et gagnant contraire : il est ajouté sous « Belote (2) ».

## 12. Skull King

De 2 à 8 joueurs, les mêmes pendant toute la partie.

### Déroulement

- **10 manches** : 1 carte par joueur à la première, puis une de plus à chaque manche. À 8 joueurs, 8 cartes aux manches 9 et 10 : le paquet n'en permet pas plus.
- Le premier donneur est choisi à chaque partie. La distribution tourne dans le sens horaire ; le voisin de gauche du donneur commence.
- Avant de jouer, chacun annonce sa **mise** : les plis qu'il pense remporter.

### Score d'une manche

| Mise | Réussie | Ratée |
|---|---|---|
| 1 ou plus | 20 points par pli, plus les bonus | −10 par pli d'écart, en trop ou en moins |
| 0 | 10 × cartes distribuées | −10 × cartes distribuées, quel que soit le nombre de plis |

**Bonus** : un seul total par joueur et par manche, seulement si une mise de 1 ou plus est réussie.

| Dans un pli remporté | Bonus |
|---|---|
| 14 vert, jaune ou violet | 10 chacun |
| 14 noir | 20 |
| Sirène prise par un pirate | 20 chacune |
| Pirate pris par Skull King | 30 chacun |
| Skull King pris par une sirène | 40 |

### Variantes

Toutes désactivées au départ, et fixées pour toute la partie.

- **Bonus même si la mise est ratée** : les bonus des plis remportés s'ajoutent aussi à une mise ratée, mise à zéro comprise.
- **Kraken** : il peut détruire un pli, que personne ne remporte.
- **Baleine blanche** : elle peut faire défausser un pli, que personne ne remporte.
- **Butin** : 20 points de bonus pour chacun des deux alliés, celui qui a joué la carte et celui qui l'a remportée, si leurs **deux** mises sont réussies. Deux alliances au plus par joueur et par manche. Pas proposé à 2 joueurs.

Effets entre variantes :

- Le Butin demande deux mises réussies, même si les bonus d'une mise ratée sont gardés. Il est ajouté à la main au total des bonus : l'app rappelle la règle, sans la vérifier.
- Une mise à zéro réussie n'a pas d'autre bonus que le Butin : 20 ou 40.
- Une mise à zéro se compte toujours sur les cartes distribuées, même si un pli est détruit.
- Le Kraken et la Baleine peuvent prendre chacun un pli dans la même manche.
- À 8 joueurs, toujours 8 cartes au plus, même avec les cartes de ces variantes.

### Contrôles de la saisie

- Mise et plis : de 0 au nombre de cartes. La somme des mises est libre.
- La somme des plis est égale au nombre de cartes. À 2 joueurs, elle peut être plus petite : le reste va au fantôme, le troisième jeu de cartes, qui ne marque pas de points.
- **Pli détruit** : avec le Kraken ou la Baleine blanche, une case par carte dit qu'un pli a été perdu ; il en faut alors un de moins. À 2 joueurs, rien à cocher : un pli peut déjà manquer.
- Bonus : un multiple de 10, 240 au plus, ou 280 avec le Butin et une mise réussie. Aucun bonus sans pli remporté, sauf le Butin. 240 est le cas extrême : tous les 14 (50), deux sirènes (40) et cinq pirates (150).

### Saisie d'une manche

- **Deux pages** : les mises avant de jouer, avec le nombre de cartes, le donneur et le premier joueur ; puis les plis et les bonus. « Modifier les mises » revient en arrière sans rien perdre.
- Un bonus n'est demandé qu'au joueur qui peut en avoir un ; case vide : 0. Un bonus tapé avant de corriger les plis ne compte plus si la mise devient ratée.
- Tout est gardé au fil de la frappe : fermer l'app ne perd rien. Un nombre impossible est signalé, mais pas gardé.
- La correction de la dernière manche s'ouvre sur les plis ; ses mises se modifient aussi.

### Écran d'une partie

- En-tête : manches jouées sur celles prévues. Sous « Lancer la manche » : cartes, donneur et premier joueur de la prochaine manche.
- Tableau des manches : sous chaque score, la mise et les plis (« 2/1 »).
- Les paramètres d'une partie ne se modifient pas.
- À égalité en tête, « Jouer une manche de départage » remplace « Reprendre ».
- Le rappel des règles ne cite que ce qui vaut pour la partie : nombre de joueurs et variantes actives.

### Nouvelle partie

- Joueurs dans le sens horaire, premier donneur, variantes et séries. Le donneur est à choisir à chaque partie : sans lui, elle ne commence pas.
- « Dernière partie » et « Rejouer » reprennent les joueurs et les variantes. À 2 joueurs, le Butin est retiré ; il revient avec un troisième.

### Fin de partie

- La partie s'arrête après la 10e manche, ou à la main. Le plus grand total gagne.
- **Égalité** : la victoire est partagée et la place suivante est sautée (1, 1, 3). Une **manche de départage** est proposée : tous les joueurs la jouent, avec autant de cartes qu'à la dernière manche.
- **Reprendre ou dupliquer** : une partie arrêtée à la main continue comme prévu ; si toutes les manches sont jouées, une de plus s'ajoute, sans rien demander.
- Seule la **dernière manche** peut être corrigée ou supprimée. Supprimer un départage permet de le rejouer ; supprimer aussi la 10e manche ramène la partie à 10 manches.

### Exemples de référence

| N° | Cartes | Mise | Plis | Bonus | Score |
|---|---|---|---|---|---|
| 1 | 3 | 3 | 3 | – | 60 |
| 2 | 5 | 2 | 4 | – | −20 |
| 3 | 5 | 4 | 2 | – | −20 |
| 4 | 7 | 0 | 0 | – | 70 |
| 5 | 9 | 0 | 2 | – | −90 |
| 6 | 9 | 0 | 1 | – | −90 |
| 7 | 6 | 1 | 1 | 14 jaune, Skull King pris par une sirène : 50 | 70 |
| 8 | 6 | 2 | 1 | 14 noir remporté, perdu car la mise est ratée | −10 |
| 9 | 8, à la manche 10, à 8 joueurs | 0 | 0 | – | 80 |

| N° | Avec une variante | Sans | Avec |
|---|---|---|---|
| 10 | Bonus gardé : mise 2, 1 pli, 14 noir | −10 | −10 + 20 = 10 |
| 11 | Bonus gardé : 9 cartes, mise 0, 1 pli, 14 noir | −90 | −90 + 20 = −70 |
| 12 | Bonus gardé : mise 3, 1 pli, 14 noir | −20 | −20 + 20 = 0 |
| 13 | Butin : 6 cartes, mise 0, 0 pli, un allié qui réussit aussi | 60 | 60 + 20 = 80 |
| 14 | Kraken ou Baleine : 6 cartes, plis 1, 0 et 4 | Refusé | Accepté, avec un pli signalé perdu |

Partie entière : mise/plis, bonus éventuel, puis total.

| Manche | Camille | Paul | Julie |
|---|---|---|---|
| 1 | 0/0 → 10 | 1/1, bonus 10 → 30 | 0/0 → 10 |
| 2 | 1/1 → 30 | 1/0 → 20 | 0/1 → −10 |
| 3 | 2/2, bonus 30 → 100 | 0/0 → 50 | 1/1 → 10 |
| 4 | 1/2 → 90 | 2/1 → 40 | 1/1, bonus 40 → 70 |
| 5 | 0/0 → 140 | 3/3 → 100 | 1/2 → 60 |
| 6 | 2/1 → 130 | 1/1, bonus 20 → 140 | 4/4 → 140 |
| 7 | 3/3, bonus 10 → 200 | 0/1 → 70 | 3/3 → 200 |
| 8 | 2/4 → 180 | 2/2 → 110 | 3/2 → 190 |
| 9 | 4/4 → 260 | 3/3, bonus 60 → 230 | 0/2 → 100 |
| 10 | 3/4 → **250** | 2/1 → 220 | 5/5, bonus 50 → **250** |
| Départage, 10 cartes | 3/3 → 310 | 4/3 → 210 | 4/4 → **330** |

- Après la manche 10 : Camille et Julie 1res, Paul 3e. Après le départage, Julie gagne seule.
- Manche 10 corrigée, Camille à 4/4 : 340, elle gagne seule.

## 13. Prévu

### Idées

- Fonctionnalités retenues et idées gardées : [PROPOSITIONS.md](PROPOSITIONS.md). Elles ne s'appliquent pas tant qu'elles ne sont pas écrites ici.
- Volet « Réglages » : s'il doit recevoir plus de réglages, il deviendra une page.
- Évolution possible, non décidée : calculer les points d'une manche de Papayoo à partir d'une photo des cartes.
