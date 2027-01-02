<!-- SY-specific file -->
[English](WHATS_NEW.md) · **Français** · [Page d'accueil](README.fr.md)

# Nouveautés de Ikkiyomi

Ce que cette version ajoute (🆕) ou corrige (🔧) par rapport à [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY), jour par jour. Pour savoir ce que contient chaque version publiée, voir la [page des versions](https://github.com/DrainLife0/Ikkiyomi/releases).

<!-- Une ligne courte par fonction (🆕) ou correction (🔧), sous sa date, la plus récente en haut. Garder WHATS_NEW.md identique. -->

## 2 janvier 2027

* 🆕 L'application a un nouveau nom, Ikkiyomi, et un nouveau logo
* 🆕 L'application a un nouvel identifiant et une nouvelle clé de signature. La version 1.13.2.3 s'installe à côté des versions 1.13.2.1 et 1.13.2.2 au lieu de les mettre à jour : transférez votre bibliothèque avec une sauvegarde, puis désinstallez l'ancienne application
* 🆕 « Tester les sources » a son icône dans l'onglet Sources, sans menu à ouvrir avant
* 🆕 L'onglet Mises à jour regroupe les chapitres sortis le même jour pour un manga, touchez la ligne pour les voir. Un interrupteur dans les filtres de l'onglet rétablit la liste complète
* 🆕 Choix de la catégorie sur laquelle la bibliothèque s'ouvre, dans les réglages de la bibliothèque
* 🆕 « Tester les sources » est aussi dans l'onglet Migration. Les sources qui ne répondent pas passent en haut, avec la raison en rouge
* 🆕 Une notification prévient quand une sauvegarde automatique échoue
* 🔧 Une erreur de connexion sécurisée conseille maintenant d'essayer un autre DNS
* 🔧 L'écran de plantage renvoie vers la page de ce projet au lieu du Discord de l'originale
* 🔧 Les outils de mesure de Google sont retirés, avec leurs deux interrupteurs
* 🔧 Les clés et les connexions gardées par l'application sont mieux protégées
* 🆕 Les textes ajoutés par Ikkiyomi sont traduits en français
* 🔧 « Tester les sources » est plus rapide : 10 sources testées à la fois au lieu de 5
* 🔧 « Tester les sources » et la recherche globale interrogent au plus 2 langues à la fois par extension, pour réduire le risque de blocage par le site
* 🔧 L'application ne demande plus l'accès à la caméra : la clé d'un serveur de synchronisation personnel se tape ou se colle, sans bouton de scan
* 🔧 L'application ne demande plus l'accès au stockage, et nécessite Android 10 ou plus récent
* 🔧 Un titre dont la migration échoue reste dans la liste, avec un message, au lieu de disparaître comme si tout s'était bien passé
* 🔧 La recherche approfondie d'une migration garde le titre trouvé quand la source est trop lente pour répondre à toutes ses demandes
* 🔧 Une extension périmée ne peut plus fermer l'application quand on la parcourt
* 🔧 La synchronisation Google Drive est retirée, pour se passer des services de Google. Elle ne marchait pas dans cette version, et s'y connecter fermait l'application
* 🔧 Une source qui abandonne sa propre demande affiche une erreur au lieu de charger sans fin, et n'arrête plus toute une migration
* 🔧 Une extension périmée ne peut plus fermer l'application pendant le chargement de ses chapitres, par exemple en migration
* 🔧 « A des résultats » continue d'afficher les sources trop lentes, pour pouvoir réessayer
* 🔧 En migration, le refus d'une source choisie à la main garde celle déjà trouvée
* 🔧 Une migration ne reste plus bloquée sur une source qui abandonne sa propre requête
* 🔧 Les filtres changés en cherchant dans une seule extension ne remplacent plus vos filtres mémorisés
* 🔧 Annuler « Tester les sources » n'accuse plus votre connexion

## 1er janvier 2027

* 🆕 Filtres par langue et 18+ dans la recherche globale
* 🆕 Une recherche globale vide dit pourquoi, avec un bouton pour chercher dans toutes vos sources
* 🆕 La recherche, le flux et la migration abandonnent une source après 10 secondes. La recherche et le flux permettent de réessayer
* 🆕 Écran « Tester les sources », pour voir quelles sources répondent
* 🆕 Le flux charge cinq sources à la fois au lieu d'une
* 🆕 La migration en lot préfère une source qui a atteint votre chapitre actuel, et indique les sources en échec
* 🆕 Un identifiant à elle, pour installer l'application à côté de l'originale
* 🆕 L'application cherche les mises à jour de cette version, jamais de l'originale
* 🆕 Une recherche dans la bibliothèque masque les catégories sans résultat, et la fermer laisse sur celle que vous regardiez
* 🆕 L'application s'ouvre plus vite, surtout avec une grande bibliothèque
* 🆕 La recherche globale interroge dix sources à la fois au lieu de cinq
* 🆕 En option : un thème noir total, barre du bas, panneaux et fenêtres compris
* 🆕 En option : une couverture plus visible derrière le titre d'un manga, de 25 à 75 %
* 🔧 La migration ne choisit plus une source sans chapitre
* 🔧 Les sources qui ne répondent pas ne bloquent plus les autres
* 🔧 Le flux affiche la vraie erreur au lieu de « Aucun résultat »
* 🔧 Une extension périmée affiche un message au lieu de risquer un plantage
* 🔧 Changer un filtre juste après le lancement d'une recherche ne mélange plus les résultats
* 🔧 Deux sources de même nom et de même langue ne se cachent plus l'une l'autre dans la recherche globale
* 🔧 La migration ignore les majuscules en comparant les titres
* 🔧 Le clavier ne revient plus après une recherche
* 🔧 La flèche de retour du lecteur mène au manga quand une notification a ouvert le chapitre alors que l'application était fermée
* 🔧 Le thème d'une sauvegarde restaurée s'applique aussitôt

Les fichiers concernés sont listés dans [CHANGES.md](CHANGES.md).
