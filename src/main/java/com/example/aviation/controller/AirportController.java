package com.example.aviation.controller;

import com.example.aviation.api.AirportApiResponse;
import com.example.aviation.mapper.AirportMapper;
import com.example.aviation.service.AirportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/airports")
@Tag(name = "Airports", description = "Airport information lookup")
public class AirportController {

    private static final Logger log = LoggerFactory.getLogger(AirportController.class);

    private final AirportService airportService;
    private final AirportMapper mapper;

    public AirportController(AirportService airportService, AirportMapper mapper) {
        this.airportService = airportService;
        this.mapper = mapper;
    }

    @GetMapping("/{icao}")
    @Operation(summary = "Get airport details by ICAO code")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Airport found",
            content = @Content(schema = @Schema(implementation = AirportApiResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid ICAO code format"),
        @ApiResponse(responseCode = "404", description = "Airport not found"),
        @ApiResponse(responseCode = "429", description = "Rate limit exceeded"),
        @ApiResponse(responseCode = "503", description = "Service temporarily unavailable")
    })
    public ResponseEntity<AirportApiResponse> getAirport(
            @Parameter(description = "4-letter ICAO code (uppercase)", example = "KSFO")
            @PathVariable String icao) {
        String traceId = UUID.randomUUID().toString();
        MDC.put("traceId", traceId);
        MDC.put("icao", icao);
        try {
            log.info("Received request for airport: {}", icao);
            return ResponseEntity.ok(mapper.toApiResponse(airportService.getAirport(icao)));
        } finally {
            MDC.clear();
        }
    }
}
