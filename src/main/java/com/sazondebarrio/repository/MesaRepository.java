package com.sazondebarrio.repository;

import com.sazondebarrio.model.Mesa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MesaRepository extends JpaRepository<Mesa, Long> {
    List<Mesa> findAllByOrderByNumeroAsc();
    boolean existsByNumero(int numero);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Mesa m where m.id = :id")
    Optional<Mesa> buscarParaModificar(@Param("id") Long id);

    @Query(value = "SELECT COUNT(*) FROM reserva_mesa WHERE mesa_id = :id", nativeQuery = true)
    long contarAsignaciones(@Param("id") Long id);
}
