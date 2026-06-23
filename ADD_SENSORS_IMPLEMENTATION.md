# Fonctionnalité : Ajouter Capteurs

## Résumé de l'implémentation

J'ai implémenté la fonctionnalité du bouton "Ajouter capteurs" avec une fenêtre de dialogue JavaFX.

## Détails de l'implémentation

### Fichier modifié : `DashboardController.java`

#### Méthode `addSensor()`
La méthode créée affiche une fenêtre de dialogue avec les champs suivants :
- **ID Capteur** : Identifiant unique du capteur (ex. AIR-001)
- **Localisation** : Lieu d'installation (ex. Paris 8e)
- **Type** : Sélection parmi AIR, BRUIT, ENERGIE, TRAFIC (ComboBox)
- **Statut** : Actif ou Désactivé (ComboBox, par défaut "Actif")

#### Fonctionnement
1. Clic sur le bouton "Ajouter capteurs" → affichage d'un `Dialog<ButtonType>`
2. L'utilisateur remplit les champs requis
3. Clic OK → validation (ID et Type obligatoires)
4. Insertion en base de données via `INSERT OR REPLACE INTO capteurs(...)`
5. Rafraîchissement automatique de la table des capteurs
6. Affichage d'une alerte de confirmation ou d'erreur

#### Nouvelle méthode ajoutée : `showAlert()`
Affiche une alerte simple avec un titre et un message.

### Imports ajoutés
- `javafx.scene.control.Dialog`
- `javafx.scene.control.ButtonType`
- `javafx.scene.control.TextField`
- `javafx.scene.control.ComboBox`
- `javafx.scene.layout.GridPane` (note: pas javafx.scene.control!)
- `javafx.geometry.Insets`
- `java.sql.PreparedStatement`

## Instructions d'utilisation

### Via l'interface graphique
1. Lancez l'application : `mvn javafx:run`
2. Cliquez sur le bouton "Ajouter capteurs" en haut de l'interface
3. Remplissez les champs dans la fenêtre de dialogue
4. Cliquez OK pour ajouter le capteur ou CANCEL pour annuler
5. La table des capteurs se met à jour automatiquement

### Via la ligne de commande (test)
```powershell
cd "C:\Users\pc\Downloads\SenseGrid_Complete_Project"
mvn clean compile
mvn javafx:run
```

## Cas d'utilisation

- **Ajout d'un capteur** : ID AIR-999, Localisation "Test Lab", Type AIR, Statut Actif
- **Validation** : Si l'ID existe déjà, la ligne sera remplacée (INSERT OR REPLACE)
- **Erreurs** : Si l'ID ou le Type est vide, une alerte "Erreur" s'affiche
- **Rafraîchissement** : La table des capteurs se met à jour immédiatement

## Notes techniques

- Utilise `INSERT OR REPLACE` pour éviter les doublons
- La validation s'effectue côté client (avant d'envoyer à la BDD)
- Les alertes utilisent `javafx.scene.control.Alert`
- Après succès, appel automatique à `loadSensorsSummary()` pour rafraîchir

## Compiltion
- ✅ BUILD SUCCESS (pas d'erreurs de compilation)
- Tous les imports sont corrects
- La syntaxe de la méthode `addSensor()` est valide

