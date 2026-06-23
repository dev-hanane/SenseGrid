package com.sensegrid.utils;

import java.time.format.DateTimeFormatter;

/**
 * Utilitaire centralisé pour les formats de date dans SenseGrid.
 * Garantit la cohérence du format de date/heure dans toute l'application.
 * Format : yyyy-MM-dd HH:mm:ss (avec ESPACE, pas de "T")
 */
public class DateFormatUtils {
    
    /**
     * Format standard pour les horodatages : yyyy-MM-dd HH:mm:ss
     * Utilisé pour les données CSV, la base de données, et les exports.
     */
    public static final String DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    
    /**
     * DateTimeFormatter réutilisable pour les horodatages
     */
    public static final DateTimeFormatter DATETIME_FORMATTER = 
        DateTimeFormatter.ofPattern(DATETIME_FORMAT);
    
    /**
     * Format pour les noms de fichiers : yyyyMMdd_HHmmss
     */
    public static final String FILENAME_FORMAT = "yyyyMMdd_HHmmss";
    
    /**
     * DateTimeFormatter réutilisable pour les noms de fichiers
     */
    public static final DateTimeFormatter FILENAME_FORMATTER = 
        DateTimeFormatter.ofPattern(FILENAME_FORMAT);
    
    /**
     * Format pour l'heure seule : HH:mm:ss
     */
    public static final String TIME_ONLY_FORMAT = "HH:mm:ss";
    
    /**
     * DateTimeFormatter réutilisable pour l'heure seule
     */
    public static final DateTimeFormatter TIME_ONLY_FORMATTER = 
        DateTimeFormatter.ofPattern(TIME_ONLY_FORMAT);
    
    private DateFormatUtils() {
        // Classe utilitaire, pas d'instanciation
    }
}

