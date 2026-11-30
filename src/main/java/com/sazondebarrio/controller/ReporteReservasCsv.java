package com.sazondebarrio.controller;

import com.sazondebarrio.model.Reserva;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class ReporteReservasCsv {
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private ReporteReservasCsv() {
    }

    static String generar(List<Reserva> reservas, Map<Long, String> mesas) {
        StringBuilder csv = new StringBuilder(
                "\uFEFFCódigo;Nombre;Correo;Teléfono;Fecha;Hora;Personas;Estado;Mesas;Comentarios\r\n");
        for (Reserva reserva : reservas) {
            String codigo = String.format(Locale.ROOT, "RES-%04d", reserva.getId());
            csv.append(String.join(";",
                    celda(codigo), celda(reserva.getNombre()), celda(reserva.getCorreo()),
                    celda(reserva.getTelefono()), celda(reserva.getFecha().toString()),
                    celda(reserva.getHora().format(HORA)), celda(reserva.getPersonas().toString()),
                    celda(reserva.getEstado().name()), celda(mesas.get(reserva.getId())),
                    celda(reserva.getComentarios()))).append("\r\n");
        }
        return csv.toString();
    }

    private static String celda(String valor) {
        String texto = valor == null ? "" : valor;
        String inicio = texto.stripLeading();
        if (texto.startsWith("\t") || texto.startsWith("\r") || texto.startsWith("\n")
                || (!inicio.isEmpty() && "=+-@".indexOf(inicio.charAt(0)) >= 0)) {
            texto = "'" + texto;
        }
        return "\"" + texto.replace("\"", "\"\"") + "\"";
    }
}
