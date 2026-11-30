package com.sazondebarrio.service;

import com.sazondebarrio.model.FiltroReservas;
import com.sazondebarrio.model.Reserva;
import com.sazondebarrio.repository.ReservaRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class ConsultaReservas {
    private final ReservaRepository reservas;
    private final FinalizacionReservaService finalizacion;

    public ConsultaReservas(ReservaRepository reservas, FinalizacionReservaService finalizacion) {
        this.reservas = reservas;
        this.finalizacion = finalizacion;
    }

    public List<Reserva> buscar(FiltroReservas filtro) {
        finalizacion.finalizarVencidas();
        return reservas.findAll((raiz, consulta, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (filtro.getEstado() != null) {
                condiciones.add(cb.equal(raiz.get("estado"), filtro.getEstado()));
            }
            if (filtro.getDesde() != null) {
                condiciones.add(cb.greaterThanOrEqualTo(raiz.get("fecha"), filtro.getDesde()));
            }
            if (filtro.getHasta() != null) {
                condiciones.add(cb.lessThanOrEqualTo(raiz.get("fecha"), filtro.getHasta()));
            }
            if (filtro.getQ() != null && !filtro.getQ().isBlank()) {
                String texto = filtro.getQ().strip().toLowerCase(Locale.ROOT);
                String patron = "%" + texto.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
                List<Predicate> coincidencias = new ArrayList<>(List.of(
                        cb.like(cb.lower(raiz.get("nombre")), patron, '!'),
                        cb.like(cb.lower(raiz.get("correo")), patron, '!'),
                        cb.like(raiz.get("telefono"), patron, '!')));
                Long codigo = interpretarCodigo(texto);
                if (codigo != null) {
                    coincidencias.add(cb.equal(raiz.get("id"), codigo));
                }
                condiciones.add(cb.or(coincidencias.toArray(Predicate[]::new)));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        }, Sort.by("id"));
    }

    private Long interpretarCodigo(String texto) {
        String numero = texto.startsWith("res-") ? texto.substring(4) : texto;
        if (!numero.matches("[0-9]{1,19}")) {
            return null;
        }
        try {
            return Long.parseLong(numero);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
