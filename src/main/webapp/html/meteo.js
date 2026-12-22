// Meteo attuale da Open-Meteo (https://open-meteo.com): gratuito e senza chiave.
const DESCRIZIONI_METEO = {
    0: 'sereno', 1: 'quasi sereno', 2: 'parzialmente nuvoloso', 3: 'coperto', 45: 'nebbia', 48: 'nebbia',
    51: 'pioviggine', 53: 'pioviggine', 55: 'pioviggine', 56: 'pioviggine gelata', 57: 'pioviggine gelata',
    61: 'pioggia debole', 63: 'pioggia', 65: 'pioggia forte', 66: 'pioggia gelata', 67: 'pioggia gelata',
    71: 'neve debole', 73: 'neve', 75: 'neve forte', 77: 'nevischio', 80: 'rovesci', 81: 'rovesci',
    82: 'rovesci forti', 85: 'rovesci di neve', 86: 'rovesci di neve',
    95: 'temporale', 96: 'temporale con grandine', 99: 'temporale con grandine'
};

async function getWeather(latitude, longitude) {
    const target = document.getElementById('weather');
    const url = `https://api.open-meteo.com/v1/forecast?latitude=${latitude}&longitude=${longitude}`
        + '&current=temperature_2m,weather_code';
    try {
        const response = await fetch(url);
        if (!response.ok) {
            throw new Error(`HTTP ${response.status}`);
        }
        const { current } = await response.json();
        const description = DESCRIZIONI_METEO[current.weather_code] || 'meteo';
        target.textContent = `${description} - ${current.temperature_2m}°C`;
    } catch (error) {
        console.error('Errore nel recuperare i dati meteo:', error);
        target.textContent = 'non disponibile';
    }
}
