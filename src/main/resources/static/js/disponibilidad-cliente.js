(() => {
    const boton = document.getElementById('consultarDisponibilidad');
    const mensaje = document.getElementById('resultadoDisponibilidad');
    const campos = ['fecha', 'hora', 'personas'].map(id => document.getElementById(id));
    if (!boton || !mensaje || campos.some(c => !c)) return;
    let version = 0;
    let solicitud;
    const mostrar = (texto, tipo) => {
        mensaje.className = 'alert alert-' + tipo + ' mt-3 mb-0';
        mensaje.textContent = texto;
        mensaje.hidden = false;
    };
    const reiniciar = () => {
        version++;
        if (solicitud) solicitud.abort();
        mensaje.hidden = true;
        mensaje.className = 'alert mt-3 mb-0';
        mensaje.textContent = '';
        boton.disabled = false;
    };
    campos.forEach(c => {
        c.addEventListener('input', reiniciar);
        c.addEventListener('change', reiniciar);
    });
    boton.addEventListener('click', async () => {
        reiniciar();
        const [fecha, hora, personas] = campos.map(c => c.value);
        if (!fecha || !hora || !personas || !Number.isInteger(Number(personas)) || Number(personas) < 1 || Number(personas) > 12) {
            mostrar('Completa la fecha, hora y cantidad de personas (1 a 12).', 'warning');
            return;
        }
        const actual = version;
        solicitud = new AbortController();
        boton.disabled = true;
        mostrar('Consultando disponibilidad...', 'secondary');
        try {
            const url = new URL(boton.dataset.url, window.location.origin);
            url.search = new URLSearchParams({fecha, hora, personas}).toString();
            const respuesta = await fetch(url, {signal: solicitud.signal, cache: 'no-store', credentials: 'same-origin', headers: {'Accept':'application/json'}});
            if (!respuesta.ok || respuesta.redirected || !(respuesta.headers.get('content-type') || '').includes('application/json')) throw new Error('Respuesta inválida');
            const datos = await respuesta.json();
            if (actual !== version) return;
            const tipos = {DISPONIBLE:'success', SIN_CAPACIDAD:'warning', INVALIDA:'warning', POR_VERIFICAR:'warning'};
            mostrar(datos.mensaje, tipos[datos.estado] || 'secondary');
        } catch (e) {
            if (actual !== version || e.name === 'AbortError') return;
            mostrar('No se pudo consultar la disponibilidad. Comprueba tu sesión e inténtalo nuevamente.', 'danger');
        } finally {
            if (actual === version) boton.disabled = false;
        }
    });
})();