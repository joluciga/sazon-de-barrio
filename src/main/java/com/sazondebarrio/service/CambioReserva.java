package com.sazondebarrio.service;

import com.sazondebarrio.model.EstadoReserva;

import java.time.LocalDate;
import java.time.LocalTime;

record CambioReserva(Long id, String destinatario, LocalDate fecha, LocalTime hora, EstadoReserva estado) { }
