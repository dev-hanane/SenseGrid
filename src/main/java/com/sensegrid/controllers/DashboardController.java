package com.sensegrid.controllers;

import com.sensegrid.database.DatabaseManager;
import com.sensegrid.models.MeasurementData;
import com.sensegrid.models.SensorSummary;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import javafx.fxml.FXML;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableView;
import javafx.scene.control.Dialog;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.geometry.Insets;

import javafx.scene.layout.GridPane;

import javafx.util.Duration;

import java.io.FileWriter;
import javafx.stage.FileChooser;
import java.io.File;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.awt.Desktop;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import com.sensegrid.utils.DateFormatUtils;

public class DashboardController {

    // Capteurs table
    @FXML private TableView<SensorSummary> sensorTable;
    @FXML private TableColumn<SensorSummary, String> idColumn;
    @FXML private TableColumn<SensorSummary, String> typeColumn;
    @FXML private TableColumn<SensorSummary, String> locationColumn;
    @FXML private TableColumn<SensorSummary, String> statusColumn;
    @FXML private TableColumn<SensorSummary, String> lastTimeColumn;

    // Mesures table
    @FXML private TableView<MeasurementData> measurementsTable;
    @FXML private TableColumn<MeasurementData, String> mIdColumn;
    @FXML private TableColumn<MeasurementData, String> mCapteurColumn;
    @FXML private TableColumn<MeasurementData, String> mTypeColumn;
    @FXML private TableColumn<MeasurementData, String> mValueColumn;
    @FXML private TableColumn<MeasurementData, String> mUnitColumn;
    @FXML private TableColumn<MeasurementData, String> mTimeColumn;
    @FXML private Button viewAllMeasurementsBtn; // may be null if FXML changed
    @FXML private Button loadMoreBtn;
    private int measurementsLimit = 6;

    // Other UI
    @FXML private Button addSensorBtn;
    @FXML private Button exportCsvBtn;
    @FXML private Button exportJsonBtn;
    @FXML private Label currentTimeLabel;

    public void initialize() {
        configureTables();

        loadSensorsSummary();
        loadRecentMeasurements();

        startAutoRefresh();
        configureButtons();
        startClockUpdate();
        // configure loadMore button if present in FXML
        if (loadMoreBtn != null) {
            loadMoreBtn.setOnAction(e -> {
                measurementsLimit += 7;
                loadRecentMeasurements();
            });
        }
    }

    private void configureTables() {
        idColumn.setCellValueFactory(c -> c.getValue().idProperty());
        typeColumn.setCellValueFactory(c -> c.getValue().typeProperty());
        locationColumn.setCellValueFactory(c -> c.getValue().emplacementProperty());
        statusColumn.setCellValueFactory(c -> c.getValue().statutProperty());
        lastTimeColumn.setCellValueFactory(c -> c.getValue().lastTimeProperty());
        // align last time to center-right
        lastTimeColumn.setStyle("-fx-alignment: CENTER-RIGHT;");

        // Make table columns use constrained resize so all columns remain visible
        sensorTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        idColumn.setPrefWidth(80);
        typeColumn.setPrefWidth(110);
        locationColumn.setPrefWidth(220);
        lastTimeColumn.setPrefWidth(140);
        statusColumn.setPrefWidth(100);

        // status column with interactive button to toggle Actif/Désactivé
        statusColumn.setCellFactory(col -> new TableCell<SensorSummary, String>() {
            private final Button statusBtn = new Button();
            {
                statusBtn.setStyle("-fx-padding: 5 10; -fx-font-weight: bold; -fx-border-radius: 4; -fx-cursor: hand;");
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    boolean isActive = "Actif".equalsIgnoreCase(item);

                    // Use a separate Label as graphic to ensure icon is rendered even if emoji font is missing
                    Label icon = new Label(isActive ? "\u2714" : "\u2716"); // ✔ or ✖
                    icon.setStyle("-fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 0 4 0 0;");

                    statusBtn.setText(isActive ? "Actif" : "Désactivé");
                    statusBtn.setGraphic(icon);
                    statusBtn.setContentDisplay(ContentDisplay.LEFT);
                    statusBtn.setGraphicTextGap(5);

                    statusBtn.setStyle(isActive
                            ? "-fx-background-color: #2ecc71; -fx-text-fill: white; -fx-padding: 4 10; -fx-font-weight: bold; -fx-border-radius: 4; -fx-cursor: hand; -fx-font-size: 11px;"
                            : "-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-padding: 4 10; -fx-font-weight: bold; -fx-border-radius: 4; -fx-cursor: hand; -fx-font-size: 11px;");

                    statusBtn.setOnAction(e -> {
                        SensorSummary sensor = getTableView().getItems().get(getIndex());
                        String newStatus = isActive ? "Désactivé" : "Actif";
                        updateSensorStatus(sensor.idProperty().get(), newStatus);
                        sensor.statutProperty().set(newStatus);
                    });

                    setGraphic(statusBtn);
                }
            }
        });

        mIdColumn.setCellValueFactory(c -> c.getValue().idProperty());
        mCapteurColumn.setCellValueFactory(c -> c.getValue().capteurProperty());
        mTypeColumn.setCellValueFactory(c -> c.getValue().typeProperty());
        mValueColumn.setCellValueFactory(c -> c.getValue().valeurProperty());
        mUnitColumn.setCellValueFactory(c -> c.getValue().uniteProperty());
        mTimeColumn.setCellValueFactory(c -> c.getValue().horodatageProperty());

        // measurements table sizing and coloring
        measurementsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        mIdColumn.setPrefWidth(80);
        mCapteurColumn.setPrefWidth(150);
        mTypeColumn.setPrefWidth(110);
        mValueColumn.setPrefWidth(120);
        mUnitColumn.setPrefWidth(80);
        mTimeColumn.setPrefWidth(150);

        // color the value cell based on numeric value (simple heuristic)
        mValueColumn.setCellFactory(col -> new TableCell<MeasurementData, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    try {
                        double v = Double.parseDouble(item.replace(',', '.'));
                        if (v > 500) {
                            setStyle("-fx-background-color: transparent;");
                        } else if (v > 200) {
                            setStyle("-fx-background-color: transparent;");
                        } else {
                            setStyle("-fx-background-color: transparent;");
                        }
                    } catch (NumberFormatException ex) {
                        setStyle("");
                    }
                }
            }
        });
    }

    private void loadSensorsSummary() {
        try (Connection conn = DatabaseManager.connect();
             Statement stmt = conn.createStatement()) {
            // Retrieve sensor list from capteurs table, joining latest measurement timestamp
            String sql = "SELECT c.capteurId, c.localisation, c.type, c.statut, lm.lastTime " +
                    "FROM capteurs c LEFT JOIN (SELECT capteurId, MAX(horodatage) AS lastTime FROM mesures GROUP BY capteurId) lm " +
                    "ON c.capteurId = lm.capteurId ORDER BY c.capteurId";

            ResultSet rs = stmt.executeQuery(sql);

            ObservableList<SensorSummary> sensors = FXCollections.observableArrayList();

            while (rs.next()) {
                String capId = rs.getString("capteurId");
                String localisation = rs.getString("localisation");
                String type = rs.getString("type");
                String statut = rs.getString("statut");
                String lastTime = rs.getString("lastTime");

                String name = localisation != null && !localisation.isBlank() ? localisation : capId;

                sensors.add(new SensorSummary(capId, name, type, localisation != null ? localisation : "", statut != null ? statut : "Actif", lastTime != null ? lastTime : ""));
            }

            sensorTable.setItems(sensors);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadRecentMeasurements() {
        try (Connection conn = DatabaseManager.connect();
             Statement stmt = conn.createStatement()) {

            // show most recent measurements (limit controlled by measurementsLimit)
            String sql = "SELECT id, capteurId, type, valeur, unite, horodatage FROM mesures ORDER BY horodatage DESC LIMIT " + measurementsLimit;
            ResultSet rs = stmt.executeQuery(sql);

            ObservableList<MeasurementData> measures = FXCollections.observableArrayList();

            while (rs.next()) {
                String id = String.valueOf(rs.getInt("id"));
                String cap = rs.getString("capteurId");
                String type = rs.getString("type");
                String valeur = String.format("%.2f", rs.getDouble("valeur"));
                String unite = rs.getString("unite");
                String horo = rs.getString("horodatage");

                measures.add(new MeasurementData(id, cap, type, valeur, unite != null ? unite : "", horo));
            }

            measurementsTable.setItems(measures);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void startAutoRefresh() {
        Timeline timeline = new Timeline(new KeyFrame(Duration.minutes(10), e -> {
            loadSensorsSummary();
            loadRecentMeasurements();
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    private void configureButtons() {
        addSensorBtn.setOnAction(e -> addSensor());
        exportCsvBtn.setOnAction(e -> exportToCSV());
        exportJsonBtn.setOnAction(e -> exportToJSON());
        if (viewAllMeasurementsBtn != null) {
            viewAllMeasurementsBtn.setOnAction(e -> System.out.println("Voir tout l'historique - à implémenter"));
        }
    }

    private void startClockUpdate() {
        Timeline clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateClock()));
        clockTimeline.setCycleCount(Timeline.INDEFINITE);
        clockTimeline.play();
    }

    private void updateClock() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
        currentTimeLabel.setText(now.format(formatter));
    }

    private void updateSensorStatus(String sensorId, String newStatus) {
        String sql = "UPDATE capteurs SET statut = ? WHERE capteurId = ?";
        try (var conn = DatabaseManager.connect(); var ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setString(2, sensorId);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                // if no row updated, insert new capteur row
                try (var ins = conn.prepareStatement("INSERT OR REPLACE INTO capteurs(capteurId, localisation, type, statut) VALUES(?,?,?,?)")) {
                    ins.setString(1, sensorId);
                    ins.setString(2, "");
                    ins.setString(3, "");
                    ins.setString(4, newStatus);
                    ins.executeUpdate();
                }
            }
            System.out.println("Statut du capteur " + sensorId + " changé à: " + newStatus);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void addSensor() {
        // Create a dialog to add a new sensor
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Ajouter un Capteur");
        dialog.setHeaderText("Entrez les informations du nouveau capteur");
        dialog.initOwner(addSensorBtn.getScene().getWindow());

        // Create layout with labels and fields
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        grid.getStyleClass().add("dialog-grid");

        TextField idField = new TextField();
        idField.setPromptText("ex. AIR-001");
        idField.getStyleClass().add("dialog-input");
        TextField localisationField = new TextField();
        localisationField.setPromptText("ex. Paris 8e");
        localisationField.getStyleClass().add("dialog-input");
        ComboBox<String> typeCombo = new ComboBox<>();
        typeCombo.getItems().addAll("AIR", "BRUIT", "ENERGIE", "TRAFIC");
        typeCombo.setPrefWidth(200);
        typeCombo.getStyleClass().add("dialog-input");
        ComboBox<String> statutCombo = new ComboBox<>();
        statutCombo.getItems().addAll("Actif", "Désactivé");
        statutCombo.setValue("Actif");
        statutCombo.setPrefWidth(200);
        statutCombo.getStyleClass().add("dialog-input");

        javafx.scene.control.Label idLabel = new javafx.scene.control.Label("ID Capteur :");
        idLabel.getStyleClass().add("dialog-label");
        javafx.scene.control.Label locLabel = new javafx.scene.control.Label("Localisation :");
        locLabel.getStyleClass().add("dialog-label");
        javafx.scene.control.Label typeLabel = new javafx.scene.control.Label("Type :");
        typeLabel.getStyleClass().add("dialog-label");
        javafx.scene.control.Label statutLabel = new javafx.scene.control.Label("Statut :");
        statutLabel.getStyleClass().add("dialog-label");

        grid.add(idLabel, 0, 0);
        grid.add(idField, 1, 0);
        grid.add(locLabel, 0, 1);
        grid.add(localisationField, 1, 1);
        grid.add(typeLabel, 0, 2);
        grid.add(typeCombo, 1, 2);
        grid.add(statutLabel, 0, 3);
        grid.add(statutCombo, 1, 3);

        // Apply a specific style class to the dialog pane so we can theme it via CSS
        dialog.getDialogPane().getStyleClass().add("add-sensor-dialog");
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        // style the OK / Cancel buttons inside the dialog
        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        Button cancelBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        if (okBtn != null) okBtn.getStyleClass().add("dialog-ok-btn");
        if (cancelBtn != null) cancelBtn.getStyleClass().add("dialog-cancel-btn");

        // Handle OK button click
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            String capteurId = idField.getText().trim();
            String localisation = localisationField.getText().trim();
            String type = typeCombo.getValue();
            String statut = statutCombo.getValue();

            if (capteurId.isEmpty() || type == null) {
                showAlert("Erreur", "Veuillez remplir l'ID et le type du capteur.");
                return;
            }

            try (Connection conn = DatabaseManager.connect()) {
                String sql = "INSERT OR REPLACE INTO capteurs(capteurId, localisation, type, statut) VALUES(?,?,?,?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, capteurId);
                    ps.setString(2, localisation);
                    ps.setString(3, type);
                    ps.setString(4, statut);
                    ps.executeUpdate();
                    System.out.println("Capteur " + capteurId + " ajouté avec succès.");
                    loadSensorsSummary(); // Refresh the sensors table
                }
            } catch (Exception e) {
                showAlert("Erreur", "Erreur lors de l'ajout du capteur : " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /**
     * Display a simple alert dialog
     */
    private void showAlert(String title, String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void exportToCSV() {
        // Show a dialog to ask for start/end datetime interval
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Exporter CSV - Intervalle");
        dialog.setHeaderText("Choisissez l'intervalle de temps pour l'export des mesures");
        dialog.initOwner(exportCsvBtn.getScene().getWindow());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        grid.getStyleClass().add("dialog-grid");

        DateTimeFormatter fmt = DateFormatUtils.DATETIME_FORMATTER;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime defaultFrom = now.minusDays(1);

        TextField fromField = new TextField();
        fromField.setPromptText(DateFormatUtils.DATETIME_FORMAT);
        fromField.setText(defaultFrom.format(fmt));
        fromField.getStyleClass().add("dialog-input");

        TextField toField = new TextField();
        toField.setPromptText(DateFormatUtils.DATETIME_FORMAT);
        toField.setText(now.format(fmt));
        toField.getStyleClass().add("dialog-input");

        javafx.scene.control.Label fromLabel = new javafx.scene.control.Label("Début (yyyy-MM-dd HH:mm:ss) :");
        fromLabel.getStyleClass().add("dialog-label");
        javafx.scene.control.Label toLabel = new javafx.scene.control.Label("Fin (yyyy-MM-dd HH:mm:ss) :");
        toLabel.getStyleClass().add("dialog-label");

        grid.add(fromLabel, 0, 0);
        grid.add(fromField, 1, 0);
        grid.add(toLabel, 0, 1);
        grid.add(toField, 1, 1);

        dialog.getDialogPane().getStyleClass().add("add-sensor-dialog");
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        Button cancelBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        if (okBtn != null) okBtn.getStyleClass().add("dialog-ok-btn");
        if (cancelBtn != null) cancelBtn.getStyleClass().add("dialog-cancel-btn");

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            String fromText = fromField.getText().trim();
            String toText = toField.getText().trim();

            LocalDateTime fromDt;
            LocalDateTime toDt;
            try {
                fromDt = LocalDateTime.parse(fromText, fmt);
                toDt = LocalDateTime.parse(toText, fmt);
            } catch (DateTimeParseException ex) {
                showAlert("Erreur", "Format de date invalide. Utilisez: " + DateFormatUtils.DATETIME_FORMAT);
                return;
            }

            if (toDt.isBefore(fromDt)) {
                showAlert("Erreur", "La date de fin doit être postérieure à la date de début.");
                return;
            }

            String fileName = "export_" + now.format(DateFormatUtils.FILENAME_FORMATTER) + ".csv";

            String sql = "SELECT id, capteurId, type, valeur, unite, horodatage FROM mesures WHERE horodatage >= ? AND horodatage <= ? ORDER BY horodatage DESC";
            try (Connection conn = DatabaseManager.connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, fromDt.format(fmt));
                ps.setString(2, toDt.format(fmt));
                ResultSet rs = ps.executeQuery();

                // Ask the user where to save the CSV (Downloads folder suggested)
                FileChooser fileChooser = new FileChooser();
                fileChooser.setTitle("Enregistrer le fichier CSV");
                fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichiers CSV", "*.csv"));
                fileChooser.setInitialFileName(fileName);
                File downloads = new File(System.getProperty("user.home"), "Downloads");
                if (downloads.exists() && downloads.isDirectory()) {
                    try {
                        fileChooser.setInitialDirectory(downloads);
                    } catch (Exception ignore) {
                        // ignore security restrictions
                    }
                }

                File target = fileChooser.showSaveDialog(exportCsvBtn.getScene().getWindow());
                if (target == null) {
                    // user cancelled
                    rs.close();
                    return;
                }

                // Stream results directly to the chosen file using UTF-8
                try (var writer = Files.newBufferedWriter(target.toPath(), StandardCharsets.UTF_8)) {
                    writer.append("ID Mesure;Capteur;Type;Valeur;Unité;Horodatage\n");
                    boolean any = false;
                    while (rs.next()) {
                        any = true;
                        writer.append(String.valueOf(rs.getInt("id"))).append(";");
                        writer.append(rs.getString("capteurId") != null ? rs.getString("capteurId") : "").append(";");
                        writer.append(rs.getString("type") != null ? rs.getString("type") : "").append(";");
                        writer.append(String.format("%.2f", rs.getDouble("valeur"))).append(";");
                        writer.append(rs.getString("unite") != null ? rs.getString("unite") : "").append(";");
                        writer.append(rs.getString("horodatage") != null ? rs.getString("horodatage") : "").append("\n");
                    }
                    writer.flush();

                    if (!any) {
                        // delete empty file to avoid leaving an empty CSV
                        try { Files.deleteIfExists(target.toPath()); } catch (IOException ex) { /* ignore */ }
                        showAlert("Export CSV", "Aucune mesure trouvée dans l'intervalle sélectionné.");
                    } else {
                        showAlert("Export CSV", "Export CSV effectué: " + target.getAbsolutePath());
                        // Optionally open the folder containing the file for convenience
                        try {
                            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(target.getParentFile());
                        } catch (Exception ex) {
                            // ignore failure to open folder
                        }
                    }
                }

            } catch (Exception e) {
                showAlert("Erreur", "Erreur lors de l'export CSV : " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private void exportToJSON() {
        // Show a dialog to ask for start/end datetime interval
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Exporter JSON - Intervalle");
        dialog.setHeaderText("Choisissez l'intervalle de temps pour l'export des mesures");
        dialog.initOwner(exportJsonBtn.getScene().getWindow());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        grid.getStyleClass().add("dialog-grid");

        DateTimeFormatter fmt = DateFormatUtils.DATETIME_FORMATTER;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime defaultFrom = now.minusDays(1);

        TextField fromField = new TextField();
        fromField.setPromptText(DateFormatUtils.DATETIME_FORMAT);
        fromField.setText(defaultFrom.format(fmt));
        fromField.getStyleClass().add("dialog-input");

        TextField toField = new TextField();
        toField.setPromptText(DateFormatUtils.DATETIME_FORMAT);
        toField.setText(now.format(fmt));
        toField.getStyleClass().add("dialog-input");

        javafx.scene.control.Label fromLabel = new javafx.scene.control.Label("Début (yyyy-MM-dd HH:mm:ss) :");
        fromLabel.getStyleClass().add("dialog-label");
        javafx.scene.control.Label toLabel = new javafx.scene.control.Label("Fin (yyyy-MM-dd HH:mm:ss) :");
        toLabel.getStyleClass().add("dialog-label");

        grid.add(fromLabel, 0, 0);
        grid.add(fromField, 1, 0);
        grid.add(toLabel, 0, 1);
        grid.add(toField, 1, 1);

        dialog.getDialogPane().getStyleClass().add("add-sensor-dialog");
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        Button cancelBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        if (okBtn != null) okBtn.getStyleClass().add("dialog-ok-btn");
        if (cancelBtn != null) cancelBtn.getStyleClass().add("dialog-cancel-btn");

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            String fromText = fromField.getText().trim();
            String toText = toField.getText().trim();

            LocalDateTime fromDt;
            LocalDateTime toDt;
            try {
                fromDt = LocalDateTime.parse(fromText, fmt);
                toDt = LocalDateTime.parse(toText, fmt);
            } catch (DateTimeParseException ex) {
                showAlert("Erreur", "Format de date invalide. Utilisez: " + DateFormatUtils.DATETIME_FORMAT);
                return;
            }

            if (toDt.isBefore(fromDt)) {
                showAlert("Erreur", "La date de fin doit être postérieure à la date de début.");
                return;
            }

            String fileName = "export_" + now.format(DateFormatUtils.FILENAME_FORMATTER) + ".json";

            String sql = "SELECT id, capteurId, type, valeur, unite, horodatage FROM mesures WHERE horodatage >= ? AND horodatage <= ? ORDER BY horodatage DESC";
            try (Connection conn = DatabaseManager.connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, fromDt.format(fmt));
                ps.setString(2, toDt.format(fmt));
                ResultSet rs = ps.executeQuery();

                // Ask the user where to save the JSON
                FileChooser fileChooser = new FileChooser();
                fileChooser.setTitle("Enregistrer le fichier JSON");
                fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichiers JSON", "*.json"));
                fileChooser.setInitialFileName(fileName);
                File downloads = new File(System.getProperty("user.home"), "Downloads");
                if (downloads.exists() && downloads.isDirectory()) {
                    try {
                        fileChooser.setInitialDirectory(downloads);
                    } catch (Exception ignore) {
                        // ignore security restrictions
                    }
                }

                File target = fileChooser.showSaveDialog(exportJsonBtn.getScene().getWindow());
                if (target == null) {
                    // user cancelled
                    rs.close();
                    return;
                }

                // Stream results directly to the chosen file using UTF-8 with proper JSON formatting
                try (var writer = Files.newBufferedWriter(target.toPath(), StandardCharsets.UTF_8)) {
                    writer.append("{\n  \"mesures\": [\n");
                    boolean any = false;
                    int rowCount = 0;
                    while (rs.next()) {
                        if (any) writer.append(",\n");
                        any = true;
                        writer.append("    {\n");
                        writer.append("      \"id\": \"").append(String.valueOf(rs.getInt("id"))).append("\",\n");
                        writer.append("      \"capteur\": \"").append(rs.getString("capteurId") != null ? escapeJsonString(rs.getString("capteurId")) : "").append("\",\n");
                        writer.append("      \"type\": \"").append(rs.getString("type") != null ? escapeJsonString(rs.getString("type")) : "").append("\",\n");
                        writer.append("      \"valeur\": ").append(String.format("%.2f", rs.getDouble("valeur"))).append(",\n");
                        writer.append("      \"unite\": \"").append(rs.getString("unite") != null ? escapeJsonString(rs.getString("unite")) : "").append("\",\n");
                        writer.append("      \"horodatage\": \"").append(rs.getString("horodatage") != null ? escapeJsonString(rs.getString("horodatage")) : "").append("\"\n");
                        writer.append("    }");
                        rowCount++;
                    }
                    writer.append("\n  ]\n}\n");
                    writer.flush();

                    if (rowCount == 0) {
                        // delete empty file to avoid leaving an empty JSON
                        try { Files.deleteIfExists(target.toPath()); } catch (IOException ex) { /* ignore */ }
                        showAlert("Export JSON", "Aucune mesure trouvée dans l'intervalle sélectionné.");
                    } else {
                        showAlert("Export JSON", "Export JSON effectué: " + target.getAbsolutePath());
                        // Optionally open the folder containing the file for convenience
                        try {
                            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(target.getParentFile());
                        } catch (Exception ex) {
                            // ignore failure to open folder
                        }
                    }
                }

            } catch (Exception e) {
                showAlert("Erreur", "Erreur lors de l'export JSON : " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /**
     * Escape special characters in JSON strings
     */
    private String escapeJsonString(String input) {
        if (input == null) return "";
        return input
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}