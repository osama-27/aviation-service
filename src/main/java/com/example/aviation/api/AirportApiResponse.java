package com.example.aviation.api;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class AirportApiResponse {
    private String icao;
    private String iata;
    private String name;
    private String city;
    private String state;
    private String country;
    private Double latitude;
    private Double longitude;
    private Integer elevationFeet;
    private Boolean hasTower;
    private Integer runwayCount;

    public String getIcao() { return icao; }
    public void setIcao(String icao) { this.icao = icao; }

    public String getIata() { return iata; }
    public void setIata(String iata) { this.iata = iata; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public Integer getElevationFeet() { return elevationFeet; }
    public void setElevationFeet(Integer elevationFeet) { this.elevationFeet = elevationFeet; }

    public Boolean getHasTower() { return hasTower; }
    public void setHasTower(Boolean hasTower) { this.hasTower = hasTower; }

    public Integer getRunwayCount() { return runwayCount; }
    public void setRunwayCount(Integer runwayCount) { this.runwayCount = runwayCount; }
}
