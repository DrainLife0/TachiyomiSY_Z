[English](README.md) · **Français**

# TachiyomiSY_Z

Une version personnelle et non officielle de [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY), un lecteur de mangas libre et gratuit pour Android, lui-même basé sur [Mihon](https://github.com/mihonapp/mihon).

Je suis un simple amateur : j'y ajoute les quelques fonctions que je souhaitais, sans prétention ni garantie. Tout le mérite revient aux auteurs d'origine, que je remercie pour leur travail.

Le code de cette version est écrit avec l'aide de [Claude](https://claude.com), l'IA d'Anthropic.

> [!IMPORTANT]
> Cette version n'est ni faite ni prise en charge par les équipes de TachiyomiSY et de Mihon. Merci de ne pas leur signaler ses problèmes.

## Nouveautés

Ce que cette version ajoute (🆕) ou corrige (🔧) par rapport à TachiyomiSY.

<!-- Une ligne courte par fonction (🆕) ou correction (🔧), sous sa date, la plus récente en haut. Garder README.md identique. -->

> **2 janvier 2027**
>
> * 🆕 « Test sources » a son icône dans l'onglet Sources, sans menu à ouvrir avant
> * 🔧 L'application ne demande plus l'accès à la caméra : la clé d'un serveur de synchronisation personnel se tape ou se colle, sans bouton de scan
> * 🔧 L'application ne demande plus l'accès au stockage, et nécessite Android 10 ou plus récent
> * 🔧 Un titre dont la migration échoue reste dans la liste, avec un message, au lieu de disparaître comme si tout s'était bien passé
> * 🔧 La recherche approfondie d'une migration garde le titre trouvé quand la source est trop lente pour répondre à toutes ses demandes
> * 🔧 Une extension périmée ne peut plus fermer l'application quand on la parcourt
> * 🔧 Une source qui abandonne sa propre demande affiche une erreur au lieu de charger sans fin, et n'arrête plus toute une migration
> * 🔧 Une extension périmée ne peut plus fermer l'application pendant le chargement de ses chapitres, par exemple en migration
> * 🔧 « A des résultats » continue d'afficher les sources trop lentes, pour pouvoir réessayer
> * 🔧 En migration, le refus d'une source choisie à la main garde celle déjà trouvée
> * 🔧 Une migration ne reste plus bloquée sur une source qui abandonne sa propre requête
> * 🔧 Les filtres changés en cherchant dans une seule extension ne remplacent plus vos filtres mémorisés
> * 🔧 Annuler « Test sources » n'accuse plus votre connexion
>
> **1er janvier 2027**
>
> * 🆕 Filtres par langue et 18+ dans la recherche globale
> * 🆕 Une recherche globale vide dit pourquoi, avec un bouton pour chercher dans toutes vos sources
> * 🆕 La recherche, le flux et la migration abandonnent une source après 10 secondes ; la recherche et le flux permettent de réessayer
> * 🆕 Écran « Test sources », pour voir quelles sources répondent
> * 🆕 Le flux charge cinq sources à la fois au lieu d'une
> * 🆕 La migration en lot préfère une source qui a atteint votre chapitre actuel, et indique les sources en échec
> * 🆕 L'application s'appelle TachiyomiSY_Z, pour la distinguer de l'originale
> * 🆕 Un + vert sur l'icône, et un identifiant à elle pour l'installer à côté de l'originale
> * 🆕 L'application cherche les mises à jour de cette version, jamais de l'originale
> * 🆕 Une recherche dans la bibliothèque masque les catégories sans résultat, et la fermer laisse sur celle que vous regardiez
> * 🆕 L'application s'ouvre plus vite, surtout avec une grande bibliothèque
> * 🆕 La recherche globale interroge dix sources à la fois au lieu de cinq
> * 🆕 En option : un thème noir total, barre du bas, panneaux et fenêtres compris
> * 🆕 En option : une couverture plus visible derrière le titre d'un manga, de 25 à 75 %
> * 🔧 La migration ne choisit plus une source sans chapitre
> * 🔧 Les sources qui ne répondent pas ne bloquent plus les autres
> * 🔧 Le flux affiche la vraie erreur au lieu de « Aucun résultat »
> * 🔧 Une extension périmée affiche un message au lieu de risquer un plantage
> * 🔧 Changer un filtre juste après le lancement d'une recherche ne mélange plus les résultats
> * 🔧 Deux sources de même nom et de même langue ne se cachent plus l'une l'autre dans la recherche globale
> * 🔧 La migration ignore les majuscules en comparant les titres
> * 🔧 Le clavier ne revient plus après une recherche
> * 🔧 La flèche de retour du lecteur mène au manga quand une notification a ouvert le chapitre alors que l'application était fermée
> * 🔧 Le thème d'une sauvegarde restaurée s'applique aussitôt

Tout le reste vient de TachiyomiSY : voir [sa liste de fonctions](https://github.com/jobobby04/TachiyomiSY#features) (en anglais).

## Téléchargement

**[Télécharger la dernière version](https://github.com/DrainLife0/TachiyomiSY_Z/releases/latest)**, pour Android 10 ou plus récent. Sous Android 8 et 9, restez en [1.13.2.1](https://github.com/DrainLife0/TachiyomiSY_Z/releases/tag/1.13.2.1) : l'application proposera les versions suivantes, mais elles ne s'installeront pas.

* La plupart des téléphones récents : `TachiyomiSY_Z-arm64-v8a.apk`
* En cas de doute : `TachiyomiSY_Z.apk`, plus gros mais prévu pour tous les appareils

Elle s'installe à côté de l'application d'origine, puis propose ses propres mises à jour. Pour récupérer votre bibliothèque, créez une sauvegarde dans l'application que vous utilisez et restaurez-la dans celle-ci.

Pour obtenir l'application d'origine, voir la [page de TachiyomiSY](https://github.com/jobobby04/TachiyomiSY#download).

## Signalements et participation

Pour signaler un problème ou proposer une idée pour TachiyomiSY_Z, [écrivez ici](https://github.com/DrainLife0/TachiyomiSY_Z/issues), en français ou en anglais. C'est un projet personnel : je ne peux promettre ni réponse ni correction. Les extensions ne sont pas faites ici, leurs problèmes ne peuvent donc pas y être corrigés.

Voir aussi le [guide de contribution](CONTRIBUTING.md) et le [code de conduite](CODE_OF_CONDUCT.md), en anglais.

## Remerciements

* [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY), par jobobby04 et [ses contributeurs](https://github.com/jobobby04/TachiyomiSY/graphs/contributors)
* [Mihon](https://github.com/mihonapp/mihon) et [ses contributeurs](https://github.com/mihonapp/mihon/graphs/contributors)
* Les projets dont TachiyomiSY dit être issu ou reprendre des fonctions : TachiyomiAZ, J2K et Neko
* Les personnes que TachiyomiSY remercie : Az, She11Shocked, Carlos et Goldbattle pour les recommandations de mangas, et She11Shocked pour le filtre de suivi et la recherche par état de suivi
* AntsyLich et cuong-tran, pour des corrections reprises du code de Mihon en développement : [sources de même nom](https://github.com/mihonapp/mihon/commit/2d8f0075d1ccca6eac8e8bf2b186990182085d8b), [titres en migration](https://github.com/mihonapp/mihon/commit/762f71d4db313f3cf461ce14d59b2bf4d3f93252), [clavier](https://github.com/mihonapp/mihon/commit/31290404705828be6de0a91dfcf8ceccf5d002eb), [flèche du lecteur](https://github.com/mihonapp/mihon/commit/42edc14e37a1b87794ffe1d893d9b1106dd58901) et [thème](https://github.com/mihonapp/mihon/commit/dc9428d8d4dacb6b0a4f166dee849d0a6ab3dfef)
* YozenPixel, pour les [catégories masquées pendant une recherche](https://github.com/jobobby04/TachiyomiSY/pull/1700), proposées à TachiyomiSY
* Smol Ame, pour les idées du [thème noir total](https://github.com/Smol-Ame/Chai/commit/6925e623078b0bfef3d442beb65166008853fba5) et de la [couverture plus visible](https://github.com/Smol-Ame/Chai/commit/87608ff9e4e4bb0657fb566630df8a04381bcf1c), venues de Chai
* Google, pour l'icône [Material Symbols](https://github.com/google/material-design-icons) du bouton « Test sources »

## Licence

TachiyomiSY_Z est sous [licence Apache 2.0](LICENSE), comme les projets dont il est issu. [CHANGES.md](CHANGES.md) liste les fichiers modifiés par rapport à TachiyomiSY.

Mention de droits d'auteur de Mihon :

> Copyright © 2015 Javier Tomás<br>
> Copyright © 2024 Mihon Open Source Project

Les développeurs de cette application n'ont aucun lien avec les fournisseurs de contenu disponibles, et cette application n'héberge aucun contenu.
