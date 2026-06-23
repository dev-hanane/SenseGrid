package com.sensegrid.utils;

import com.sensegrid.database.DatabaseManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * Utility to fix database entries
 */
public class DatabaseFixer {
    
    public static void main(String[] args) {
        try {
            // Ensure SQLite JDBC driver is loaded
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.err.println("SQLite JDBC driver not found");
            e.printStackTrace();
            return;
        }
        fixChampselyseesLocation();
    }
    
    public static void fixChampselyseesLocation() {
        String sql = "UPDATE capteurs SET localisation = ? WHERE localisation LIKE '%Champs%'";
        try (Connection conn = DatabaseManager.connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, "Champs-Elysees");
            int rowsUpdated = ps.executeUpdate();
            System.out.println("✓ Capteurs mis à jour: " + rowsUpdated);
            
            // Also update in mesures table for consistency
            String sqlMesures = "UPDATE mesures SET localisation = ? WHERE localisation LIKE '%Champs%'";
            try (PreparedStatement psMesures = conn.prepareStatement(sqlMesures)) {
                psMesures.setString(1, "Champs-Elysees");
                int rowsMesuresUpdated = psMesures.executeUpdate();
                System.out.println("✓ Mesures mises à jour: " + rowsMesuresUpdated);
            }
            
            // Verify the changes
            String verify = "SELECT COUNT(*) as count FROM capteurs WHERE localisation = 'Champs-Elysees'";
            try (var stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(verify)) {
                if (rs.next()) {
                    System.out.println("✓ Vérification: " + rs.getInt("count") + " entrées avec la localisation corrigée");
                }
            }
            
        } catch (Exception e) {
            System.err.println("✗ Erreur lors de la mise à jour: " + e.getMessage());
            e.printStackTrace();
        }
    }
}


