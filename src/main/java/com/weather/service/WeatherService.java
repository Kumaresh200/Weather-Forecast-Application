package com.weather.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.weather.model.ForecastItem;
import com.weather.model.ForecastResponse;
import com.weather.model.WeatherResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;


import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class WeatherService {

    private static final Logger logger = LoggerFactory.getLogger(WeatherService.class);

    @Value("${openweather.api.key}")
    private String apiKey;

    @Value("${openweather.api.base-url}")
    private String baseUrl;

    @Value("${openweather.api.units}")
    private String units;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Fetch current weather data for a given city.
     */
    public WeatherResponse getCurrentWeather(String city) {
        String url = String.format("%s/weather?q=%s&appid=%s&units=%s", baseUrl, city, apiKey, units);
        logger.debug("Fetching current weather from: {}", url.replace(apiKey, "***"));

        try {
            String jsonResponse = restTemplate.getForObject(url, String.class);
            return parseCurrentWeather(jsonResponse);
        } catch (HttpClientErrorException.NotFound e) {
            throw new RuntimeException("City not found: " + city);
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new RuntimeException("Invalid API key. Please check your OpenWeatherMap API key.");
        } catch (Exception e) {
            logger.error("Error fetching current weather for city: {}", city, e);
            throw new RuntimeException("Failed to fetch weather data: " + e.getMessage());
        }
    }

    /**
     * Fetch 5-day forecast for a given city, grouped by day.
     */
    public ForecastResponse getForecast(String city) {
        String url = String.format("%s/forecast?q=%s&appid=%s&units=%s", baseUrl, city, apiKey, units);
        logger.debug("Fetching forecast from: {}", url.replace(apiKey, "***"));

        try {
            String jsonResponse = restTemplate.getForObject(url, String.class);
            return parseForecast(jsonResponse, city);
        } catch (HttpClientErrorException.NotFound e) {
            throw new RuntimeException("City not found: " + city);
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new RuntimeException("Invalid API key. Please check your OpenWeatherMap API key.");
        } catch (Exception e) {
            logger.error("Error fetching forecast for city: {}", city, e);
            throw new RuntimeException("Failed to fetch forecast data: " + e.getMessage());
        }
    }

    // ─── Parsers ──────────────────────────────────────────────────────────────

    private WeatherResponse parseCurrentWeather(String json) throws Exception {
        JsonNode root = objectMapper.readTree(json);

        WeatherResponse response = new WeatherResponse();
        response.setCity(root.path("name").asText());
        response.setCountry(root.path("sys").path("country").asText());
        response.setTemperature(root.path("main").path("temp").asDouble());
        response.setFeelsLike(root.path("main").path("feels_like").asDouble());
        response.setTempMin(root.path("main").path("temp_min").asDouble());
        response.setTempMax(root.path("main").path("temp_max").asDouble());
        response.setHumidity(root.path("main").path("humidity").asInt());
        response.setDescription(capitalize(root.path("weather").get(0).path("description").asText()));
        response.setIcon(root.path("weather").get(0).path("icon").asText());
        response.setWindSpeed(String.format("%.1f m/s", root.path("wind").path("speed").asDouble()));
        response.setVisibility(root.path("visibility").asInt(0) / 1000); // convert to km
        response.setSunrise(root.path("sys").path("sunrise").asLong());
        response.setSunset(root.path("sys").path("sunset").asLong());

        return response;
    }

    private ForecastResponse parseForecast(String json, String city) throws Exception {
        JsonNode root = objectMapper.readTree(json);
        String country = root.path("city").path("country").asText();
        String resolvedCity = root.path("city").path("name").asText();

        // OpenWeatherMap /forecast returns data every 3 hours — group by day
        Map<LocalDate, List<JsonNode>> dayMap = new LinkedHashMap<>();
        DateTimeFormatter displayFmt = DateTimeFormatter.ofPattern("EEE, MMM d");

        for (JsonNode item : root.path("list")) {
            long dt = item.path("dt").asLong();
            LocalDate date = Instant.ofEpochSecond(dt).atZone(ZoneId.systemDefault()).toLocalDate();
            dayMap.computeIfAbsent(date, k -> new ArrayList<>()).add(item);
        }

        List<ForecastItem> forecastItems = new ArrayList<>();
        LocalDate today = LocalDate.now();
        int dayCount = 0;

        for (Map.Entry<LocalDate, List<JsonNode>> entry : dayMap.entrySet()) {
            if (entry.getKey().equals(today) || dayCount >= 5) continue;

            List<JsonNode> entries = entry.getValue();
            double minTemp = entries.stream().mapToDouble(n -> n.path("main").path("temp_min").asDouble()).min().orElse(0);
            double maxTemp = entries.stream().mapToDouble(n -> n.path("main").path("temp_max").asDouble()).max().orElse(0);
            int humidity = (int) entries.stream().mapToInt(n -> n.path("main").path("humidity").asInt()).average().orElse(0);
            double windSpeed = entries.stream().mapToDouble(n -> n.path("wind").path("speed").asDouble()).average().orElse(0);

            // Use midday reading for description/icon if available, otherwise first
            JsonNode representative = entries.stream()
                    .filter(n -> {
                        long dt = n.path("dt").asLong();
                        int hour = Instant.ofEpochSecond(dt).atZone(ZoneId.systemDefault()).getHour();
                        return hour >= 11 && hour <= 14;
                    })
                    .findFirst()
                    .orElse(entries.get(0));

            String description = capitalize(representative.path("weather").get(0).path("description").asText());
            String icon = representative.path("weather").get(0).path("icon").asText();

            ForecastItem fi = new ForecastItem(
                    entry.getKey().format(displayFmt),
                    entry.getKey().getDayOfWeek().toString().substring(0, 1)
                            + entry.getKey().getDayOfWeek().toString().substring(1).toLowerCase(),
                    Math.round(minTemp * 10.0) / 10.0,
                    Math.round(maxTemp * 10.0) / 10.0,
                    description,
                    icon,
                    humidity,
                    Math.round(windSpeed * 10.0) / 10.0
            );
            forecastItems.add(fi);
            dayCount++;
        }

        return new ForecastResponse(resolvedCity, country, forecastItems);
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
