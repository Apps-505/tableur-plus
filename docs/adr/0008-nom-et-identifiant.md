# 0008. Nom « Sans rancune », logo et identifiant Android

- Statut : Acceptée
- Date : 2026-12-27

## Contexte

L'ADR [0001](0001-une-seule-appli.md) prévoyait un nom et un identifiant provisoires, à remplacer une seule fois, avant toute publication sur le Play Store.

Vérification du 2026-12-27 : un jeu de soirée « Sans Rancune » (`com.socialgamesstudio.sansrancune`) existe sur le Play Store, et `sansrancune.com` appartient à une marque de vêtements. Les marques déposées à l'INPI n'ont pas été vérifiées.

## Décision

Choix du propriétaire, informé de cette vérification :

- Nom : **Sans rancune**, le même en anglais. Sous-titre : « Scores sans animosité. »
- Logo : une carte couronnée fait un clin d'œil à une carte triste, sur le bleu canard de l'appli ([sources](../design/logo/README.md)). Il est aussi à gauche du nom, sur l'accueil.
- Identifiant Android : `com.apps505.sansrancune`, en remplacement de `com.leclaude.tableurplus`. Changement fait à part.
- Adresse du site : `sans-rancune.pages.dev`, si elle est libre. Changement fait à part.
- Le dépôt n'est pas renommé pour l'instant.
- Les noms internes ne changent pas : paquets Kotlin `com.leclaude.tableurplus`, base `tableur-plus.db`, format et nom des fichiers de sauvegarde.

## Conséquences

- Les sauvegardes déjà faites restent lisibles.
- Nouvel identifiant, nouvelle adresse : Android et le navigateur y verront une autre appli, sans les parties. Exporter une sauvegarde avant, puis l'importer.
- Risque accepté : confusion avec l'autre appli du même nom. Chercher la marque à l'INPI avant une publication.
- Alternatives écartées : « Revanche ! », « Tablée », « Beau joueur ».
