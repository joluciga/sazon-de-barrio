// Rellena el modal de confirmación de eliminación con los datos de la reserva elegida
// y apunta el formulario a /reservas/{id}/eliminar.
const modalEliminar = document.getElementById('modalEliminar');
if (modalEliminar) {
    modalEliminar.addEventListener('show.bs.modal', function (evento) {
        const datos = evento.relatedTarget.dataset;
        const formulario = document.getElementById('formEliminar');
        document.getElementById('eliminarNumero').textContent = datos.numero;
        document.getElementById('eliminarNombre').textContent = datos.nombre;
        formulario.action = formulario.dataset.base + datos.id + '/eliminar';
    });
}
