package com.example.aviation.client;

import com.example.aviation.dto.AirportResponse;
import com.example.aviation.exception.AirportNotFoundException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AviationWeatherClientTest {

    private MockWebServer mockWebServer;
    private AviationWeatherClientImpl client;

    @BeforeEach
    void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
        client = new AviationWeatherClientImpl(
                WebClient.builder(),
                mockWebServer.url("/").toString(),
                "TestAgent/1.0",
                new SimpleMeterRegistry()
        );
    }

    @AfterEach
    void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    @Test
    void shouldMapAirportSuccessfully() {
        String json = "[{\"icaoId\":\"KSFO\",\"iataId\":\"SFO\",\"name\":\"SAN FRANCISCO/SAN FRANCISCO INTL\",\"state\":\"CA\",\"country\":\"US\",\"lat\":37.6188,\"lon\":-122.3754,\"elev\":4,\"tower\":\"T\",\"runways\":[{\"id\":\"01L/19R\",\"dimension\":\"7650x200\",\"surface\":\"A\",\"alignment\":28}]}]";
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(json));

        AirportResponse result = client.fetchAirport("KSFO");

        assertThat(result.getIcao()).isEqualTo("KSFO");
        assertThat(result.getIata()).isEqualTo("SFO");
        assertThat(result.getName()).isEqualTo("SAN FRANCISCO/SAN FRANCISCO INTL");
        assertThat(result.getCity()).isEqualTo("SAN FRANCISCO");
        assertThat(result.getState()).isEqualTo("CA");
        assertThat(result.getCountry()).isEqualTo("US");
        assertThat(result.getLatitude()).isEqualTo(37.6188);
        assertThat(result.getLongitude()).isEqualTo(-122.3754);
        assertThat(result.getElevationFeet()).isEqualTo(4);
        assertThat(result.getHasTower()).isTrue();
        assertThat(result.getRunwayCount()).isEqualTo(1);
    }

    @Test
    void shouldThrowNotFoundForEmptyResponse() {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("[]"));

        assertThatThrownBy(() -> client.fetchAirport("XXXX"))
                .isInstanceOf(AirportNotFoundException.class)
                .hasMessageContaining("Airport not found for ICAO: XXXX");
    }

    @Test
    void shouldThrowNotFoundFor204Response() {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(204));

        assertThatThrownBy(() -> client.fetchAirport("XXXX"))
                .isInstanceOf(AirportNotFoundException.class)
                .hasMessageContaining("Airport not found for ICAO: XXXX");
    }
}
