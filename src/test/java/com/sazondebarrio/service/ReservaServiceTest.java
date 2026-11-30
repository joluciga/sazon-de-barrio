package com.sazondebarrio.service;

import com.sazondebarrio.exception.ReservaNoEncontradaException;
import com.sazondebarrio.model.Reserva;
import com.sazondebarrio.repository.ReservaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de las reglas de negocio y del CRUD (sin base de datos: el repositorio es un mock). */
@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    @Mock
    private ReservaRepository repositorio;

    @Mock
    private AsignacionMesaService asignaciones;

    @InjectMocks
    private ReservaService servicio;

    @Test
    void loslunesElLocalEstaCerrado() {
        assertTrue(servicio.esDiaCerrado(LocalDate.of(2030, 1, 7)));   // lunes
        assertFalse(servicio.esDiaCerrado(LocalDate.of(2030, 1, 8)));  // martes
    }

    @Test
    void soloSeAceptanHorasEntre12y20() {
        assertTrue(servicio.estaFueraDeHorario(LocalTime.of(11, 45)));
        assertFalse(servicio.estaFueraDeHorario(LocalTime.of(12, 0)));
        assertFalse(servicio.estaFueraDeHorario(LocalTime.of(20, 0)));
        assertTrue(servicio.estaFueraDeHorario(LocalTime.of(20, 15)));
    }

    @Test
    void detectaFechasYaPasadas() {
        assertTrue(servicio.yaPaso(LocalDate.of(2020, 1, 1), LocalTime.of(13, 0)));
        assertFalse(servicio.yaPaso(LocalDate.of(2099, 1, 1), LocalTime.of(13, 0)));
    }

    @Test
    void buscarPorIdInexistenteLanzaExcepcion() {
        when(repositorio.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ReservaNoEncontradaException.class, () -> servicio.buscarPorId(99L));
    }

    @Test
    void actualizarCopiaLosDatosEditables() {
        Reserva existente = new Reserva();
        existente.setId(1L);
        existente.setNombre("Ana");
        existente.setPersonas(4);
        when(repositorio.findById(1L)).thenReturn(Optional.of(existente));
        when(repositorio.save(any(Reserva.class))).thenAnswer(i -> i.getArgument(0));

        Reserva datos = new Reserva();
        datos.setNombre("Ana Torres");
        datos.setPersonas(6);
        datos.setFecha(LocalDate.of(2099, 1, 3));
        datos.setHora(LocalTime.of(13, 0));

        Reserva resultado = servicio.actualizar(1L, datos);

        assertEquals(1L, resultado.getId());
        assertEquals("Ana Torres", resultado.getNombre());
        assertEquals(6, resultado.getPersonas());
    }

    @Test
    void eliminarInexistenteNoBorraNada() {
        when(repositorio.findById(5L)).thenReturn(Optional.empty());
        assertThrows(ReservaNoEncontradaException.class, () -> servicio.eliminar(5L));
        verify(repositorio, never()).delete(any(Reserva.class));
    }

    @Test
    void eliminarExistenteInvocaAlRepositorio() {
        Reserva reserva = new Reserva();
        reserva.setId(2L);
        when(repositorio.findById(2L)).thenReturn(Optional.of(reserva));
        servicio.eliminar(2L);
        verify(repositorio).delete(reserva);
    }
}
