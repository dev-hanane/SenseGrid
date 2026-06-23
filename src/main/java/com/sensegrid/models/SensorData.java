package com.sensegrid.models;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class SensorData {

    private final StringProperty capteurId;
    private final StringProperty horodatage;
    private final StringProperty valeur;
    private final StringProperty unite;
    private final StringProperty localisation;
    private final StringProperty seuilAlerte;
    private final StringProperty type;

    public SensorData(String capteurId,
                      String horodatage,
                      String valeur,
                      String unite,
                      String localisation,
                      String seuilAlerte) {

        this.capteurId = new SimpleStringProperty(capteurId);
        this.horodatage = new SimpleStringProperty(horodatage);
        this.valeur = new SimpleStringProperty(valeur);
        this.unite = new SimpleStringProperty(unite);
        this.localisation = new SimpleStringProperty(localisation);
        this.seuilAlerte = new SimpleStringProperty(seuilAlerte);
        this.type = new SimpleStringProperty("");
    }
    
    public SensorData(String capteurId,
                      String horodatage,
                      String valeur,
                      String unite,
                      String localisation,
                      String seuilAlerte,
                      String type) {

        this.capteurId = new SimpleStringProperty(capteurId);
        this.horodatage = new SimpleStringProperty(horodatage);
        this.valeur = new SimpleStringProperty(valeur);
        this.unite = new SimpleStringProperty(unite);
        this.localisation = new SimpleStringProperty(localisation);
        this.seuilAlerte = new SimpleStringProperty(seuilAlerte);
        this.type = new SimpleStringProperty(type);
    }

    public StringProperty capteurIdProperty() {
        return capteurId;
    }

    public StringProperty horodatageProperty() {
        return horodatage;
    }

    public StringProperty valeurProperty() {
        return valeur;
    }

    public StringProperty uniteProperty() {
        return unite;
    }

    public StringProperty localisationProperty() {
        return localisation;
    }

    public StringProperty seuilAlerteProperty() {
        return seuilAlerte;
    }
    
    public StringProperty typeProperty() {
        return type;
    }
}
