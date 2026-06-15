package com.example.aviation.client;

import com.example.aviation.dto.AirportResponse;

public interface AviationWeatherClient {
    AirportResponse fetchAirport(String icao);
}
