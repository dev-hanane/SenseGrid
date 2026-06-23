
package com.sensegrid.app;

import com.sensegrid.database.DatabaseManager;
import com.sensegrid.services.CSVImporter;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import com.sensegrid.services.SensorMeasurementScheduler;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        DatabaseManager.initializeDatabase();
        
        // Nettoyer les anciennes données
        DatabaseManager.clearDatabase();

        System.out.println("Importation des données CSV...");
        
        CSVImporter.importCSV(
                "dataset_air_qualite.csv",
                "AIR"
        );

        CSVImporter.importCSV(
                "dataset_trafic.csv",
                "TRAFIC"
        );

        CSVImporter.importCSV(
                "dataset_bruit.csv",
                "BRUIT"
        );

        CSVImporter.importCSV(
                "dataset_energie.csv",
                "ENERGIE"
        );
        // Ensure capteurs table is created and populated from imported mesures
        DatabaseManager.syncCapteursFromMesures();
        System.out.println("Important terminé, chargement de l'interface...");
        // Start synthetic measurement scheduler (inserts 4 measures every 10 minutes)
        try {
            SensorMeasurementScheduler scheduler = new SensorMeasurementScheduler();
            scheduler.start();
        } catch (Exception e) {
            e.printStackTrace();
        }

        FXMLLoader loader =
                new FXMLLoader(getClass().getResource("/fxml/dashboard.fxml"));

        Scene scene = new Scene(loader.load());

        scene.getStylesheets().add(
                getClass().getResource("/css/dashboard.css").toExternalForm());

        stage.setScene(scene);
        stage.setTitle("SenseGrid");
        stage.setMaximized(true);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
