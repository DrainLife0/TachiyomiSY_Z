[English](README.md) · **Français**

<img src=".github/readme-images/app-icon.png" alt="" width="96">

# Ikkiyomi

Une version personnelle et non officielle de [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY), un lecteur de mangas libre et gratuit pour Android, lui-même basé sur [Mihon](https://github.com/mihonapp/mihon).

Je suis un simple amateur : j'y ajoute les quelques fonctions que je souhaitais, sans prétention ni garantie. Tout le mérite revient aux auteurs d'origine, que je remercie pour leur travail.

Le code de cette version est écrit avec l'aide de [Claude](https://claude.com), l'IA d'Anthropic.

> [!IMPORTANT]
> Cette version n'est ni faite ni prise en charge par les équipes de TachiyomiSY et de Mihon. Merci de ne pas leur signaler ses problèmes.

> **🟢 Attention : moins d'accès à votre téléphone, pour plus de sécurité**
>
> À partir de la version 1.13.2.2, Ikkiyomi ne demande plus l'accès :
> * **à la caméra**. Elle servait seulement à scanner la clé d'un serveur de synchronisation, qui se tape ou se colle désormais.
> * **au stockage externe**. L'application utilise seulement le dossier que vous choisissez. Android 10 ou plus récent est nécessaire.
>
> La synchronisation **Google Drive** est aussi retirée. C'est une volonté de se passer des services de Google, et des GAFAM en général, pour synchroniser votre bibliothèque. Les sauvegardes et la synchronisation par serveur personnel restent disponibles.

## Nouveautés

Les principaux changements par rapport à TachiyomiSY :

* **Recherche :** filtres par langue et 18+, et dix sources interrogées à la fois. Une source qui met plus de 10 secondes est abandonnée, avec un bouton pour réessayer
* **« Tester les sources » :** un bouton dans l'onglet Sources pour voir lesquelles répondent
* **Migration :** préfère une source qui a atteint votre chapitre actuel, n'en choisit jamais une sans chapitre, et garde dans la liste ce qui n'a pas pu migrer
* **Bibliothèque et flux :** l'application s'ouvre plus vite, une recherche masque les catégories sans résultat, et le flux charge cinq sources à la fois
* **Extensions périmées :** un message au lieu d'une application qui se ferme
* **Apparence, en option :** un thème noir total et une couverture plus visible derrière le titre

**[Voir toutes les fonctions et corrections, par date](WHATS_NEW.fr.md)**

Tout le reste vient de TachiyomiSY : voir [sa liste de fonctions](https://github.com/jobobby04/TachiyomiSY#features) (en anglais).

## Téléchargement

**[Télécharger la dernière version](https://github.com/DrainLife0/Ikkiyomi/releases/latest)**, pour Android 10 ou plus récent. Sous Android 8 et 9, restez en [1.13.2.1](https://github.com/DrainLife0/Ikkiyomi/releases/tag/1.13.2.1) : l'application proposera les versions suivantes, mais elles ne s'installeront pas.

* La plupart des téléphones récents : `Ikkiyomi-arm64-v8a.apk`
* En cas de doute : `Ikkiyomi.apk`, plus gros mais prévu pour tous les appareils

Elle s'installe à côté de l'application d'origine, puis propose ses propres mises à jour. Pour récupérer votre bibliothèque, créez une sauvegarde dans l'application que vous utilisez et restaurez-la dans celle-ci.

Pour obtenir l'application d'origine, voir la [page de TachiyomiSY](https://github.com/jobobby04/TachiyomiSY#download).

## Signalements et participation

Pour signaler un problème ou proposer une idée pour Ikkiyomi, [écrivez ici](https://github.com/DrainLife0/Ikkiyomi/issues), en français ou en anglais. C'est un projet personnel : je ne peux promettre ni réponse ni correction. Les extensions ne sont pas faites ici, leurs problèmes ne peuvent donc pas y être corrigés.

Voir aussi le [guide de contribution](CONTRIBUTING.md) et le [code de conduite](CODE_OF_CONDUCT.md), en anglais.

## Remerciements

* [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY), par jobobby04 et [ses contributeurs](https://github.com/jobobby04/TachiyomiSY/graphs/contributors)
* [Mihon](https://github.com/mihonapp/mihon) et [ses contributeurs](https://github.com/mihonapp/mihon/graphs/contributors)
* Les projets dont TachiyomiSY dit être issu ou reprendre des fonctions : TachiyomiAZ, J2K et Neko
* Les personnes que TachiyomiSY remercie : Az, She11Shocked, Carlos et Goldbattle pour les recommandations de mangas, et She11Shocked pour le filtre de suivi et la recherche par état de suivi
* AntsyLich et cuong-tran, pour des corrections reprises du code de Mihon en développement : [sources de même nom](https://github.com/mihonapp/mihon/commit/2d8f0075d1ccca6eac8e8bf2b186990182085d8b), [titres en migration](https://github.com/mihonapp/mihon/commit/762f71d4db313f3cf461ce14d59b2bf4d3f93252), [clavier](https://github.com/mihonapp/mihon/commit/31290404705828be6de0a91dfcf8ceccf5d002eb), [flèche du lecteur](https://github.com/mihonapp/mihon/commit/42edc14e37a1b87794ffe1d893d9b1106dd58901) et [thème](https://github.com/mihonapp/mihon/commit/dc9428d8d4dacb6b0a4f166dee849d0a6ab3dfef)
* YozenPixel, pour les [catégories masquées pendant une recherche](https://github.com/jobobby04/TachiyomiSY/pull/1700), proposées à TachiyomiSY
* Smol Ame, pour les idées du [thème noir total](https://github.com/Smol-Ame/Chai/commit/6925e623078b0bfef3d442beb65166008853fba5) et de la [couverture plus visible](https://github.com/Smol-Ame/Chai/commit/87608ff9e4e4bb0657fb566630df8a04381bcf1c), venues de Chai
* [Komikku](https://github.com/komikku-app/komikku), pour l'idée de regrouper les chapitres d'un manga dans l'onglet Mises à jour, elle-même inspirée de J2K
* Google, pour l'icône [Material Symbols](https://github.com/google/material-design-icons) du bouton « Tester les sources »

## Licence

Ikkiyomi est sous [licence Apache 2.0](LICENSE), comme les projets dont il est issu. [CHANGES.md](CHANGES.md) liste les fichiers modifiés par rapport à TachiyomiSY.

Mention de droits d'auteur de Mihon :

> Copyright © 2015 Javier Tomás<br>
> Copyright © 2024 Mihon Open Source Project

Les développeurs de cette application n'ont aucun lien avec les fournisseurs de contenu disponibles, et cette application n'héberge aucun contenu.
