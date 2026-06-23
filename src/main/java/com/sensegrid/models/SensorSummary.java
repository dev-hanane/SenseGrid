package com.sensegrid.models;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class SensorSummary {

    private final StringProperty id;
    private final StringProperty name;
    private final StringProperty type;
    private final StringProperty emplacement;
    private final StringProperty statut;
    private final StringProperty lastTime;

    public SensorSummary(String id, String name, String type,
                         String emplacement, String statut, String lastTime) {

        this.id = new SimpleStringProperty(id);
        this.name = new SimpleStringProperty(name);
        this.type = new SimpleStringProperty(type);
        this.emplacement = new SimpleStringProperty(emplacement);
        this.statut = new SimpleStringProperty(statut);
        this.lastTime = new SimpleStringProperty(lastTime);
    }

    public StringProperty idProperty() { return id; }
    public StringProperty nameProperty() { return name; }
    public StringProperty typeProperty() { return type; }
    public StringProperty emplacementProperty() { return emplacement; }
    public StringProperty statutProperty() { return statut; }
    public StringProperty lastTimeProperty() { return lastTime; }
}

