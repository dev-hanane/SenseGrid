package com.sensegrid.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.sql.PreparedStatement;
import java.util.List;

public class DatabaseManager {

    private static final String URL =
            "jdbc:sqlite:sensegrid.db";

    public static Connection connect() throws Exception {

        return DriverManager.getConnection(URL);

    }

    public static void initializeDatabase() {

        try (Connection conn = connect();
             Statement stmt = conn.createStatement()) {

            stmt.execute("""

                    CREATE TABLE IF NOT EXISTS mesures (

                        id INTEGER PRIMARY KEY AUTOINCREMENT,

                        capteurId TEXT,
                        horodatage TEXT,
                        valeur REAL,
                        unite TEXT,
                        localisation TEXT,
                        seuil REAL,
                        type TEXT

                    )

                    """);


            // Create capteurs table to store sensor info and status
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS capteurs (
                        capteurId TEXT PRIMARY KEY,
                        localisation TEXT,
                        type TEXT,
                        statut TEXT
                    )
                    """);

            // Enable WAL to reduce write contention when scheduler inserts data
            try {
                stmt.execute("PRAGMA journal_mode=WAL;");
            } catch (Exception ignored) {}

            System.out.println("Base de données initialisée");

        } catch (Exception e) {

            e.printStackTrace();

        }
    }
    
    public static void clearDatabase() {
        try (Connection conn = connect();
             Statement stmt = conn.createStatement()) {
            
            stmt.execute("DELETE FROM mesures");
            System.out.println("Base de données nettoyée");
            
        } catch (Exception e) {
            e.printStackTrace();

        }
    }

    /**
     * Insert a batch of measurements. Each element of the list must be an Object[] with the following
     * order: capteurId (String), localisation (String), type (String), valeur (Double), unite (String), seuil (Double), horodatage (String)
     */
    public static void insertMeasurementsBatch(List<Object[]> batch) {
        String sql = "INSERT INTO mesures(capteurId, localisation, type, valeur, unite, seuil, horodatage) VALUES(?,?,?,?,?,?,?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            conn.setAutoCommit(false);
            for (Object[] r : batch) {
                ps.setString(1, r[0] != null ? String.valueOf(r[0]) : null);
                ps.setString(2, r[1] != null ? String.valueOf(r[1]) : null);
                ps.setString(3, r[2] != null ? String.valueOf(r[2]) : null);
                if (r[3] instanceof Number) ps.setDouble(4, ((Number) r[3]).doubleValue()); else ps.setDouble(4, Double.parseDouble(String.valueOf(r[3])));
                ps.setString(5, r[4] != null ? String.valueOf(r[4]) : null);
                if (r[5] instanceof Number) ps.setDouble(6, ((Number) r[5]).doubleValue()); else ps.setDouble(6, Double.parseDouble(String.valueOf(r[5])));
                ps.setString(7, r[6] != null ? String.valueOf(r[6]) : null);
                ps.addBatch();
            }
            ps.executeBatch();
            conn.commit();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Ensure capteurs table contains one row per distinct capteur present in mesures.
     * New capteurs are inserted with default statut 'Actif'.
     */
    public static void syncCapteursFromMesures() {
        String sql = "INSERT OR IGNORE INTO capteurs(capteurId, localisation, type, statut) " +
                "SELECT DISTINCT capteurId, localisation, type, 'Actif' FROM mesures";
        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}