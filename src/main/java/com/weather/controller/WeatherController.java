package com.weather.controller;

import com.weather.model.ForecastResponse;
import com.weather.model.WeatherResponse;
import com.weather.service.WeatherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/weather")
@CrossOrigin(origins = "*")
public class WeatherController {

    @Autowired
    private WeatherService weatherService;

    /**
     * GET /api/weather/current?city={city}
     * Returns current temperature, humidity, feels_like, description, etc.
     */
    @GetMapping("/current")
    public ResponseEntity<?> getCurrentWeather(@RequestParam String city) {
        if (city == null || city.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "City name cannot be empty"));
        }
        try {
            WeatherResponse response = weatherService.getCurrentWeather(city.trim());
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * GET /api/weather/forecast?city={city}
     * Returns 5-day daily forecast grouped by day.
     */
    @GetMapping("/forecast")
    public ResponseEntity<?> getForecast(@RequestParam String city) {
        if (city == null || city.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "City name cannot be empty"));
        }
        try {
            ForecastResponse response = weatherService.getForecast(city.trim());
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/ping")
    public ResponseEntity<Map<String, String>> ping() {
        return ResponseEntity.ok(Map.of("status", "Weather API is running"));
    }
}
