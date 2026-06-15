package com.example.aviation.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.Instant;

@Entity
public class AirportCacheEntity {

    @Id
    private String icao;

    @Column(nullable = false, length = 10000)
    private String jsonData;

    @Column(nullable = false)
    private Instant fetchedAt;

    public AirportCacheEntity() {
    }

    public AirportCacheEntity(String icao, String jsonData, Instant fetchedAt) {
        this.icao = icao;
        this.jsonData = jsonData;
        this.fetchedAt = fetchedAt;
    }

    public String getIcao() {
        return icao;
    }

    public void setIcao(String icao) {
        this.icao = icao;
    }

    public String getJsonData() {
        return jsonData;
    }

    public void setJsonData(String jsonData) {
        this.jsonData = jsonData;
    }

    public Instant getFetchedAt() {
        return fetchedAt;
    }

    public void setFetchedAt(Instant fetchedAt) {
        this.fetchedAt = fetchedAt;
    }
}
