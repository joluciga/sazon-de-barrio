package com.sazondebarrio.controller;

import com.sazondebarrio.model.Reserva;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ReporteReservasCsvTest {
    @Test
    void conservaAcentosYSeparadoresSinActivarFormulas() {
        Reserva reserva = new Reserva();
        reserva.setId(7L);
        reserva.setNombre("Lucía Álvarez");
        reserva.setTelefono("912345678");
        reserva.setFecha(LocalDate.of(2027, 1, 5));
        reserva.setHora(LocalTime.of(12, 0));
        reserva.setPersonas(4);
        reserva.setComentarios("  =1+1; \"comentario\"");

        String archivo = ReporteReservasCsv.generar(List.of(reserva), Map.of(7L, "2, 3"));

        assertTrue(archivo.startsWith("\uFEFFCódigo;Nombre;"));
        assertTrue(archivo.contains("\"RES-0007\";\"Lucía Álvarez\";"));
        assertTrue(archivo.endsWith("\"2, 3\";\"'  =1+1; \"\"comentario\"\"\"\r\n"));
    }
}
