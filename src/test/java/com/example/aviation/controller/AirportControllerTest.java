package com.example.aviation.controller;

import com.example.aviation.ratelimit.ClientRateLimiter;
import com.example.aviation.dto.AirportResponse;
import com.example.aviation.exception.AirportNotFoundException;
import com.example.aviation.exception.InvalidIcaoException;
import com.example.aviation.service.AirportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AirportController.class,
            excludeAutoConfiguration = {
                org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration.class,
                org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration.class
            })
class AirportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AirportService airportService;

    @MockitoBean
    private ClientRateLimiter clientRateLimiter;

    @Test
    void shouldReturnAirport() throws Exception {
        AirportResponse response = new AirportResponse();
        response.setIcao("KSFO");
        response.setIata("SFO");
        response.setName("San Francisco Intl");
        response.setCity("San Francisco");
        response.setState("CA");
        response.setCountry("US");
        response.setLatitude(37.6188);
        response.setLongitude(-122.3754);
        response.setElevationFeet(4);
        response.setHasTower(true);
        response.setRunwayCount(4);

        when(airportService.getAirport("KSFO")).thenReturn(response);

        mockMvc.perform(get("/api/v1/airports/KSFO")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.icao").value("KSFO"))
                .andExpect(jsonPath("$.iata").value("SFO"))
                .andExpect(jsonPath("$.name").value("San Francisco Intl"))
                .andExpect(jsonPath("$.city").value("San Francisco"))
                .andExpect(jsonPath("$.elevationFeet").value(4));
    }

    @Test
    void shouldReturn400ForInvalidIcao() throws Exception {
        when(airportService.getAirport("INVALID"))
                .thenThrow(new InvalidIcaoException("Invalid ICAO code"));

        mockMvc.perform(get("/api/v1/airports/INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid ICAO code"));
    }

    @Test
    void shouldReturn404ForNotFound() throws Exception {
        when(airportService.getAirport("XXXX"))
                .thenThrow(new AirportNotFoundException("Airport not found"));

        mockMvc.perform(get("/api/v1/airports/XXXX"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Airport not found"));
    }
}
