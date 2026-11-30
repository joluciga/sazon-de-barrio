package com.sazondebarrio.model;

import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class FiltroReservas {
    @Size(max = 100, message = "La búsqueda admite hasta 100 caracteres.")
    private String q;
    private EstadoReserva estado;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate desde;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hasta;

    public String getQ() { return q; }
    public void setQ(String q) { this.q = q; }
    public EstadoReserva getEstado() { return estado; }
    public void setEstado(EstadoReserva estado) { this.estado = estado; }
    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }

    public boolean rangoValido() {
        return desde == null || hasta == null || !desde.isAfter(hasta);
    }

    public boolean activo() {
        return (q != null && !q.isBlank()) || estado != null || desde != null || hasta != null;
    }
}
