package com.example.aviation.service;

import com.example.aviation.dto.AirportResponse;
import com.example.aviation.exception.AirportNotFoundException;
import com.example.aviation.exception.InvalidIcaoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AirportServiceTest {

    @Mock
    private AirportCacheService cacheService;

    @Mock
    private CacheManager cacheManager;

    private AirportService airportService;

    @BeforeEach
    void setUp() {
        airportService = new AirportService(cacheService, cacheManager);
    }

    @Test
    void shouldReturnAirportForValidIcao() {
        AirportResponse expected = new AirportResponse();
        expected.setIcao("KSFO");
        expected.setName("Test Airport");

        when(cacheService.fetch("KSFO")).thenReturn(expected);

        AirportResponse result = airportService.getAirport("KSFO");

        assertThat(result).isEqualTo(expected);
    }

    @Test
    void shouldThrowForInvalidIcao() {
        assertThatThrownBy(() -> airportService.getAirport("SF"))
                .isInstanceOf(InvalidIcaoException.class)
                .hasMessageContaining("Invalid ICAO code");

        assertThatThrownBy(() -> airportService.getAirport(null))
                .isInstanceOf(InvalidIcaoException.class);

        assertThatThrownBy(() -> airportService.getAirport("ksfo"))
                .isInstanceOf(InvalidIcaoException.class);
    }

    @Test
    void shouldPropagateNotFoundException() {
        when(cacheService.fetch("XXXX"))
                .thenThrow(new AirportNotFoundException("Not found"));

        assertThatThrownBy(() -> airportService.getAirport("XXXX"))
                .isInstanceOf(AirportNotFoundException.class);
    }
}
