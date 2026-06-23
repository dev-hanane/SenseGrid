package com.sensegrid.models;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class MeasurementData {

    private final StringProperty id;
    private final StringProperty capteur;
    private final StringProperty type;
    private final StringProperty valeur;
    private final StringProperty unite;
    private final StringProperty horodatage;

    public MeasurementData(String id, String capteur, String type,
                           String valeur, String unite, String horodatage) {

        this.id = new SimpleStringProperty(id);
        this.capteur = new SimpleStringProperty(capteur);
        this.type = new SimpleStringProperty(type);
        this.valeur = new SimpleStringProperty(valeur);
        this.unite = new SimpleStringProperty(unite);
        this.horodatage = new SimpleStringProperty(horodatage);
    }

    public StringProperty idProperty() { return id; }
    public StringProperty capteurProperty() { return capteur; }
    public StringProperty typeProperty() { return type; }
    public StringProperty valeurProperty() { return valeur; }
    public StringProperty uniteProperty() { return unite; }
    public StringProperty horodatageProperty() { return horodatage; }
}

