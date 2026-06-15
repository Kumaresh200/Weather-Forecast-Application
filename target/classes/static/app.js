// ===== Configuration =====
const API_BASE = '/api/weather';

// ===== DOM References =====
const cityInput     = document.getElementById('cityInput');
const searchBtn     = document.getElementById('searchBtn');
const loader        = document.getElementById('loader');
const mainContent   = document.getElementById('mainContent');
const emptyState    = document.getElementById('emptyState');
const errorBanner   = document.getElementById('errorBanner');
const errorMessage  = document.getElementById('errorMessage');

// Current weather elements
const cityName      = document.getElementById('cityName');
const weatherDesc   = document.getElementById('weatherDesc');
const temperature   = document.getElementById('temperature');
const feelsLike     = document.getElementById('feelsLike');
const weatherIcon   = document.getElementById('weatherIcon');
const humidity      = document.getElementById('humidity');
const tempRange     = document.getElementById('tempRange');
const windSpeed     = document.getElementById('windSpeed');
const visibility    = document.getElementById('visibility');
const sunrise       = document.getElementById('sunrise');
const sunset        = document.getElementById('sunset');

// Forecast grid
const forecastGrid  = document.getElementById('forecastGrid');

// ===== Event Listeners =====
searchBtn.addEventListener('click', handleSearch);
cityInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') handleSearch();
});

// ===== Core Search Handler =====
async function handleSearch() {
    const city = cityInput.value.trim();
    if (!city) {
        showError('Please enter a city name.');
        return;
    }
    await fetchWeather(city);
}

// ===== Fetch Both Endpoints in Parallel =====
async function fetchWeather(city) {
    showLoader();

    try {
        const [currentRes, forecastRes] = await Promise.all([
            fetch(`${API_BASE}/current?city=${encodeURIComponent(city)}`),
            fetch(`${API_BASE}/forecast?city=${encodeURIComponent(city)}`)
        ]);

        const currentData  = await currentRes.json();
        const forecastData = await forecastRes.json();

        // Handle errors from API
        if (!currentRes.ok)  throw new Error(currentData.error  || 'Failed to fetch weather data.');
        if (!forecastRes.ok) throw new Error(forecastData.error || 'Failed to fetch forecast data.');

        hideError();
        renderCurrentWeather(currentData);
        renderForecast(forecastData);
        showMainContent();

    } catch (err) {
        showError(err.message || 'Something went wrong. Please try again.');
        showEmptyState();
    }
}

// ===== Render Current Weather =====
function renderCurrentWeather(data) {
    cityName.textContent    = `${data.city}, ${data.country}`;
    weatherDesc.textContent = data.description;
    temperature.textContent = `${Math.round(data.temperature)}°C`;
    feelsLike.textContent   = `Feels like ${Math.round(data.feelsLike)}°C`;
    humidity.textContent    = `${data.humidity}%`;
    tempRange.textContent   = `${Math.round(data.tempMax)}° / ${Math.round(data.tempMin)}°`;
    windSpeed.textContent   = data.windSpeed;
    visibility.textContent  = `${data.visibility} km`;
    sunrise.textContent     = formatUnixTime(data.sunrise);
    sunset.textContent      = formatUnixTime(data.sunset);

    weatherIcon.src = getIconUrl(data.icon);
    weatherIcon.alt = data.description;
}

// ===== Render 5-Day Forecast =====
function renderForecast(data) {
    forecastGrid.innerHTML = '';

    if (!data.forecast || data.forecast.length === 0) {
        forecastGrid.innerHTML = '<p style="color: var(--text-muted); grid-column: 1/-1;">No forecast data available.</p>';
        return;
    }

    data.forecast.forEach((day, index) => {
        const card = document.createElement('div');
        card.className = 'forecast-card';
        card.style.animationDelay = `${index * 0.07}s`;

        // Extract short date label (e.g. "Mar 25")
        const dateParts = day.date.split(', ');
        const dayLabel  = dateParts[0] || day.dayOfWeek.substring(0, 3).toUpperCase();
        const dateLabel = dateParts[1] || '';

        card.innerHTML = `
            <div class="fc-day">${dayLabel}</div>
            <div class="fc-date">${dateLabel}</div>
            <img class="fc-icon" src="${getIconUrl(day.icon)}" alt="${day.description}" />
            <div class="fc-desc">${day.description}</div>
            <div class="fc-temps">
                <span class="fc-max">${Math.round(day.tempMax)}°</span>
                <span class="fc-min">${Math.round(day.tempMin)}°</span>
            </div>
            <div class="fc-humidity">💧 ${day.humidity}%</div>
        `;

        forecastGrid.appendChild(card);
    });
}

// ===== UI State Helpers =====
function showLoader() {
    loader.classList.remove('hidden');
    mainContent.classList.add('hidden');
    emptyState.classList.add('hidden');
}

function showMainContent() {
    loader.classList.add('hidden');
    mainContent.classList.remove('hidden');
    emptyState.classList.add('hidden');
    mainContent.style.animation = 'none';
    requestAnimationFrame(() => { mainContent.style.animation = ''; });
}

function showEmptyState() {
    loader.classList.add('hidden');
    mainContent.classList.add('hidden');
    emptyState.classList.remove('hidden');
}

function showError(msg) {
    errorMessage.textContent = msg;
    errorBanner.classList.remove('hidden');
}

function hideError() {
    errorBanner.classList.add('hidden');
}

// ===== Utility Functions =====

/**
 * Get OpenWeatherMap icon URL (2x resolution).
 */
function getIconUrl(iconCode) {
    return `https://openweathermap.org/img/wn/${iconCode}@2x.png`;
}

/**
 * Format a Unix timestamp to local HH:MM time.
 */
function formatUnixTime(unixTimestamp) {
    const date = new Date(unixTimestamp * 1000);
    return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: true });
}
