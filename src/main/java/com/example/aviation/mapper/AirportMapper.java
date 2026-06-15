package com.example.aviation.mapper;

import com.example.aviation.api.AirportApiResponse;
import com.example.aviation.dto.AirportResponse;
import org.springframework.stereotype.Component;

@Component
public class AirportMapper {

    public AirportApiResponse toApiResponse(AirportResponse dto) {
        if (dto == null) {
            return null;
        }
        AirportApiResponse api = new AirportApiResponse();
        api.setIcao(dto.getIcao());
        api.setIata(dto.getIata());
        api.setName(dto.getName());
        api.setCity(dto.getCity());
        api.setState(dto.getState());
        api.setCountry(dto.getCountry());
        api.setLatitude(dto.getLatitude());
        api.setLongitude(dto.getLongitude());
        api.setElevationFeet(dto.getElevationFeet());
        api.setHasTower(dto.getHasTower());
        api.setRunwayCount(dto.getRunwayCount());
        return api;
    }
}
