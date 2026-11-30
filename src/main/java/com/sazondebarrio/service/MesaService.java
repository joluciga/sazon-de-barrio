package com.sazondebarrio.service;

import com.sazondebarrio.model.Mesa;
import com.sazondebarrio.repository.MesaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MesaService {
    private final MesaRepository mesas;

    public MesaService(MesaRepository mesas) {
        this.mesas = mesas;
    }

    @Transactional(readOnly = true)
    public List<Mesa> listar() {
        return mesas.findAllByOrderByNumeroAsc();
    }

    @Transactional(readOnly = true)
    public long contarAsignaciones(Long id) {
        return mesas.contarAsignaciones(id);
    }

    @Transactional
    public void registrar(int numero, int capacidad) {
        if (numero <= 0) {
            throw new IllegalArgumentException("El número de mesa debe ser mayor que cero.");
        }
        validarCapacidad(capacidad);
        if (mesas.existsByNumero(numero)) {
            throw new IllegalArgumentException("Ya existe una mesa con ese número.");
        }
        mesas.saveAndFlush(new Mesa(numero, capacidad));
    }

    @Transactional
    public void actualizar(Long id, int capacidad, boolean activa) {
        validarCapacidad(capacidad);
        Mesa mesa = buscarParaModificar(id);
        if (mesa.getCapacidad() == capacidad && mesa.isActiva() == activa) {
            return;
        }
        verificarSinAsignaciones(id);
        mesa.setCapacidad(capacidad);
        mesa.setActiva(activa);
        mesas.saveAndFlush(mesa);
    }

    @Transactional
    public void eliminar(Long id) {
        Mesa mesa = buscarParaModificar(id);
        verificarSinAsignaciones(id);
        mesas.delete(mesa);
        mesas.flush();
    }

    private Mesa buscarParaModificar(Long id) {
        return mesas.buscarParaModificar(id)
                .orElseThrow(() -> new IllegalArgumentException("La mesa no existe."));
    }

    // Regla conservadora hasta integrar las reservas y su disponibilidad por horario.
    private void verificarSinAsignaciones(Long id) {
        if (mesas.contarAsignaciones(id) > 0) {
            throw new IllegalArgumentException("La mesa tiene asignaciones de reservas. No se puede modificar ni eliminar por ahora.");
        }
    }

    private void validarCapacidad(int capacidad) {
        if (capacidad < 1 || capacidad > 12) {
            throw new IllegalArgumentException("La capacidad debe estar entre 1 y 12 personas.");
        }
    }
}
