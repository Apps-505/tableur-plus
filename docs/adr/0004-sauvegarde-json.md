# 0004. Sauvegarde dans un seul fichier JSON

- Statut : Acceptée
- Date : 2026-12-26

## Contexte

Les données ne sont que sur le téléphone. papayo-reloaded et skyjobar ont chacune une sauvegarde qui convient au propriétaire, avec leur propre format. Il n'a que des parties de test dans ces applis : leurs fichiers n'ont pas à être relus.

## Décision

- Même fonctionnement que les anciennes applis : fichier automatique réécrit à chaque fin de partie, export, partage, import par fusion ou remplacement, rappel après 30 jours, restauration au premier lancement.
- Un seul fichier JSON, `format` = `tableur-plus`, `version` 1 : les joueurs, puis une liste de parties par jeu. Les fichiers des anciennes applis sont refusés.
- `format` et `version` sont lus en premier. Une version plus récente est refusée avec un message qui demande de mettre l'appli à jour.
- Un champ facultatif de plus garde la version. Tout autre changement l'incrémente, y compris l'ajout d'un jeu : une appli plus ancienne refuse le fichier au lieu d'en perdre une partie.
- Un fichier est vérifié en entier avant tout changement : identifiants connus, et chaque manche rejouée avec les règles de sa partie. L'import se fait en une transaction.
- Aucune permission Android : les fichiers passent par le sélecteur de documents du système.

## Conséquences

- Changer de téléphone, ou passer plus tard d'Android au web, se fait avec le même fichier.
- Un changement de règle qui rendrait invalide une ancienne manche empêcherait de relire son fichier : il faut alors le prévoir dans le convertisseur du jeu.
- Une partie déjà présente n'est pas mise à jour par une fusion, même si le fichier en contient une version plus avancée. « Remplacer » le permet.
