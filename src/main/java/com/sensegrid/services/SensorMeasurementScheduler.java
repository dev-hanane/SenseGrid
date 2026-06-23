package com.sensegrid.services;

import com.sensegrid.database.DatabaseManager;
import com.sensegrid.utils.DateFormatUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Scheduled task that generates 4 synthetic measurements (one per sensor type)
 * every 10 minutes and stores them in the database.
 */
public class SensorMeasurementScheduler {

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final Random random = new Random();

    public void start() {
        // run first immediately for dev/testing, then every 10 minutes
        scheduler.scheduleAtFixedRate(this::generateAndInsertMeasurements, 0, 10, TimeUnit.MINUTES);
    }

    public void stop() {
        scheduler.shutdownNow();
    }

    private void generateAndInsertMeasurements() {
        try {
            List<Object[]> batch = new ArrayList<>();
            String now = LocalDateTime.now().format(DateFormatUtils.DATETIME_FORMATTER);

            // Define four sensor types and some sensible units/seuils
            // Format each record: capteurId, localisation, type, valeur, unite, seuil, horodatage
            batch.add(makeRecord("AIR-001", "Centre", "AIR", randomDouble(5, 120), "µg/m3", 50.0, now));
            batch.add(makeRecord("BRUIT-001", "Rue", "BRUIT", randomDouble(30, 100), "dB", 75.0, now));
            batch.add(makeRecord("NRJ-001", "Bâtiment", "ENERGIE", randomDouble(100, 600), "kWh", 400.0, now));
            batch.add(makeRecord("TRF-001", "Avenue", "TRAFIC", randomDouble(10, 800), "veh/h", 500.0, now));

            DatabaseManager.insertMeasurementsBatch(batch);
            System.out.println("Scheduler: inserted " + batch.size() + " synthetic measurements at " + now);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Object[] makeRecord(String capteurId, String localisation, String type, double valeur, String unite, double seuil, String horodatage) {
        return new Object[]{capteurId, localisation, type, valeur, unite, seuil, horodatage};
    }

    private double randomDouble(double min, double max) {
        return min + (max - min) * random.nextDouble();
    }
}

