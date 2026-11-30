package com.sazondebarrio.repository;

import com.sazondebarrio.model.Plato;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlatoRepository extends JpaRepository<Plato, Long> {
    // Método original conservado por compatibilidad.
    List<Plato> findByDestacadoTrue();

    List<Plato> findAllByOrderByIdAsc();
    List<Plato> findByDisponibleTrue(Sort sort);
    List<Plato> findByDestacadoTrueAndDisponibleTrue();
    boolean existsByNombreIgnoreCase(String nombre);
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
