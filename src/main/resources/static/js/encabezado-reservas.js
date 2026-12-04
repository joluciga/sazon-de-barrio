(() => {
    const navegacion = document.querySelector('.navbar-sazon');
    const contenedor = document.querySelector('.tabla-reservas-contenedor');
    const tabla = contenedor?.querySelector('table');
    if (!navegacion || !tabla || typeof ResizeObserver === 'undefined') {
        return;
    }

    function ajustarEncabezado() {
        const cabeLaTabla = tabla.offsetWidth <= contenedor.clientWidth;
        contenedor.style.setProperty('--altura-navegacion', `${navegacion.getBoundingClientRect().height}px`);
        // El desplazamiento horizontal requiere conservar el contenedor con overflow.
        contenedor.classList.toggle('tabla-reservas-fija', cabeLaTabla);
    }

    ajustarEncabezado();
    const observador = new ResizeObserver(ajustarEncabezado);
    observador.observe(navegacion);
    observador.observe(contenedor);
    observador.observe(tabla);
})();
