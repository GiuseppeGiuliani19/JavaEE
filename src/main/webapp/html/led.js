// Mostra a rotazione i cartelli di una playlist, ognuno in una cornice propria: stili e misure non si mescolano.
(function () {
    const settings = document.body.dataset; // playlist, base (cartella dei cartelli), impianto (solo se deve segnalare)
    const wall = document.getElementById('led-wall');
    const SECONDS = 10;
    const wait = (seconds) => new Promise((resolve) => setTimeout(resolve, seconds * 1000));

    async function loadPlaylist() {
        const response = await fetch(settings.playlist, { cache: 'no-cache' });
        if (!response.ok) throw new Error(`Playlist: HTTP ${response.status}`);
        const xml = new DOMParser().parseFromString(await response.text(), 'text/xml');
        const files = [...xml.getElementsByTagName('file')].map((file) => file.textContent.trim()).filter(Boolean);
        if (!files.length) throw new Error('Playlist vuota');
        return files.map((file) => settings.base + file);
    }

    async function show(url) {
        const check = await fetch(url, { method: 'HEAD' });
        if (!check.ok) throw new Error(`HTTP ${check.status}`);
        const frame = document.createElement('iframe');
        frame.title = 'Cartello';
        frame.src = url;
        const loaded = new Promise((resolve) => { frame.onload = resolve; });
        wall.append(frame);
        await Promise.race([loaded, wait(5)]);
        frame.classList.add('visible');
        while (wall.firstElementChild !== frame) wall.firstElementChild.remove(); // il precedente resta finché il nuovo è pronto
    }

    async function sendReport(seconds) {
        const id = settings.impianto;
        if (!id) return;
        const body = new URLSearchParams({ idImpianto: id, idPalinsesto: id, idCartellone: id, durata: seconds });
        const response = await fetch('../DataLoggingServlet', { method: 'POST', body });
        if (!response.ok) throw new Error(`Segnale non registrato: HTTP ${response.status}`);
    }

    async function play() {
        for (;;) { // uno schermo resta acceso per giorni: un errore non deve fermarlo
            let shown = 0;
            try {
                for (const url of await loadPlaylist()) {
                    try {
                        await show(url);
                        shown += SECONDS;
                        await wait(SECONDS);
                    } catch (error) {
                        console.error(`Cartello saltato: ${url}`, error);
                    }
                }
                if (shown) await sendReport(shown);
            } catch (error) {
                console.error('Errore del palinsesto:', error);
            }
            if (!shown) await wait(SECONDS);
        }
    }

    function updateTime() {
        document.getElementById('current-time').textContent = new Date().toLocaleTimeString('it-IT');
    }

    const updateWeather = () => getWeather(38.115688, 13.361267); // Palermo
    updateTime();
    setInterval(updateTime, 1000);
    updateWeather();
    setInterval(updateWeather, 15 * 60 * 1000);
    play();
}());
