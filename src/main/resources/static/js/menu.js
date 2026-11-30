// Rellena la ventana modal con los datos del plato seleccionado.
document.getElementById('modalPlato').addEventListener('show.bs.modal', function (evento) {
    const datos = evento.relatedTarget.dataset;
    const imagen = document.getElementById('modalPlatoImagen');
    imagen.hidden = !datos.imagen;
    if (datos.imagen) {
        imagen.src = datos.imagen;
        imagen.alt = datos.nombre;
    } else {
        imagen.removeAttribute('src');
        imagen.alt = '';
    }
    document.getElementById('modalPlatoTitulo').textContent = datos.nombre;
    document.getElementById('modalPlatoDescripcion').textContent = datos.descripcion;
    document.getElementById('modalPlatoPrecio').textContent = datos.precio;
    document.getElementById('modalPlatoCategoria').textContent = datos.categoria;
});
