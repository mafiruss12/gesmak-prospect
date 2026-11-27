# GESMAK PROSPECT

Application terrain dédiée **Kotlin (Jetpack Compose) + Python (Chaquopy)** pour les commerciaux, superviseurs et la Direction de **KEVIN TECH PRO** (commercialisation et déploiement de **GESMAK**).

- **Éditeur :** KEVIN TECH PRO — AKOH Ago Armand Kevin
- **Support / WhatsApp officiel :** 05 02 01 20 11 / 07 11 16 36 61
- **Application Android :** `com.gesmak.prospect` (`Kotlin 1.9 + Jetpack Compose + Chaquopy Python 3.11 + WorkManager + Supabase`)

## Fonctionnalités intégrées
- **Prospection hors-ligne (Offline-First)** : fiche prospect 360°, capture GPS réelle, photo façade, file d'attente locale synchronisée en arrière-plan (`WorkManager`).
- **Moteur Python embarqué (`gesmak_prospect_engine.py`)** : calcul officiel de la grille tarifaire (1 à 4+ services), commissions, bonus fidélité Mois 3, acompte technique Option B (10 000 F), calculateur ROI pertes évitées, anti-doublon téléphone CI + distance GPS Haversine (< 50 m), génération contrats HTML/PDF & texte WhatsApp, et export CSV Direction.
- **Contractualisation sur place** : signature tactile sur écran + impression PDF + envoi WhatsApp immédiat.
- **Sécurité anti-fraude & Pont direct GESMAK** : aucun commercial ne peut valider un paiement ou une commission ; seule la Direction KEVIN TECH PRO valide le paiement Wave (activant automatiquement l'établissement dans GESMAK avec ses `allowed_types` et sa durée d'abonnement).
- **Mise à jour In-App (OTA)** : vérification et installation directe depuis GitHub Releases (`apk-latest`).

## Base de données Supabase
Exécutez `supabase/migrations/20261127100000_gesmak_prospect_full.sql` dans le **SQL Editor** du projet Supabase GESMAK pour activer les tables `prospect_*`, règles RLS, anti-doublon serveur et RPC d'activation automatique.
