package com.sensegrid.services;

import com.opencsv.*;

import com.sensegrid.database.DatabaseManager;
import com.sensegrid.utils.DateFormatUtils;

import java.io.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;

public class CSVImporter {

    public static void importCSV(String fileName,
                                 String type) {

        try {

            CSVReader reader = new CSVReaderBuilder(
                    new InputStreamReader(
                            CSVImporter.class.getResourceAsStream(
                                    "/data/" + fileName)
                    )
            )
                    .withCSVParser(
                            new CSVParserBuilder()
                                    .withSeparator(';')
                                    .build()
                    )
                    .build();

            Connection conn =
                    DatabaseManager.connect();

            String sql = """

                    INSERT INTO mesures
                    (capteurId, horodatage,
                     valeur, unite,
                     localisation, seuil, type)

                    VALUES (?, ?, ?, ?, ?, ?, ?)

                    """;

            PreparedStatement ps =
                    conn.prepareStatement(sql);

            String[] line;
            var formatter = DateFormatUtils.DATETIME_FORMATTER;
            
            // Passer les lignes de commentaires et l'entête
            while ((line = reader.readNext()) != null) {
                if (line.length > 0 && !line[0].startsWith("#") && 
                    !line[0].equalsIgnoreCase("capteurId")) {
                    // C'est une ligne de données valide
                    try {
                        ps.setString(1, line[0]);
                        // Utiliser l'heure actuelle au lieu de celle du CSV
                        ps.setString(2, LocalDateTime.now().format(formatter));
                        ps.setDouble(3,
                                Double.parseDouble(line[2]));
                        ps.setString(4, line[3]);
                        ps.setString(5, line[4]);
                        ps.setDouble(6,
                                Double.parseDouble(line[5]));
                        ps.setString(7, type);

                        ps.executeUpdate();
                    } catch (NumberFormatException | IndexOutOfBoundsException e) {
                        // Passer les lignes mal formatées
                        continue;
                    }
                }
            }

            conn.close();

        } catch (Exception e) {

            e.printStackTrace();

        }
    }
}