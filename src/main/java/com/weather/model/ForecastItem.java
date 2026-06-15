package com.weather.model;

public class ForecastItem {

    private String date;
    private String dayOfWeek;
    private double tempMin;
    private double tempMax;
    private String description;
    private String icon;
    private int humidity;
    private double windSpeed;

    public ForecastItem() {}

    public ForecastItem(String date, String dayOfWeek, double tempMin, double tempMax,
                        String description, String icon, int humidity, double windSpeed) {
        this.date = date;
        this.dayOfWeek = dayOfWeek;
        this.tempMin = tempMin;
        this.tempMax = tempMax;
        this.description = description;
        this.icon = icon;
        this.humidity = humidity;
        this.windSpeed = windSpeed;
    }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(String dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public double getTempMin() { return tempMin; }
    public void setTempMin(double tempMin) { this.tempMin = tempMin; }

    public double getTempMax() { return tempMax; }
    public void setTempMax(double tempMax) { this.tempMax = tempMax; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public int getHumidity() { return humidity; }
    public void setHumidity(int humidity) { this.humidity = humidity; }

    public double getWindSpeed() { return windSpeed; }
    public void setWindSpeed(double windSpeed) { this.windSpeed = windSpeed; }
}
