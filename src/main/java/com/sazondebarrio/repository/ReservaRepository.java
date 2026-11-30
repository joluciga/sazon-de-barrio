
package com.sazondebarrio.repository;

import com.sazondebarrio.model.Reserva;
import com.sazondebarrio.model.EstadoReserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReservaRepository
        extends JpaRepository<Reserva, Long>, JpaSpecificationExecutor<Reserva> {

    List<Reserva> findAllByOrderByIdAsc();

    List<Reserva>
    findByUsuario_CorreoOrderByFechaAscHoraAsc(String correo);

    @Modifying
    @Query("""
        UPDATE Reserva r
        SET r.estado = :nuevo
        WHERE r.id = :id
        AND r.usuario.id = :usuarioId
        AND r.estado = :actual
        """)
    int cambiarEstadoPropio(
            @Param("id") Long id,
            @Param("usuarioId") Long usuarioId,
            @Param("actual") EstadoReserva actual,
            @Param("nuevo") EstadoReserva nuevo);

    @Modifying
    @Query("""
        UPDATE Reserva r
        SET r.estado = :nuevo
        WHERE r.id = :id
        AND r.estado = :actual
        """)
    int cambiarEstado(
            @Param("id") Long id,
            @Param("actual") EstadoReserva actual,
            @Param("nuevo") EstadoReserva nuevo);

    @Modifying
    @Query("""
    UPDATE Reserva r
    SET r.estado = :nuevo
    WHERE r.id = :id
    AND r.estado IN :permitidos
    """)
    int cancelarReservaAdmin(
            @Param("id") Long id,
            @Param("nuevo") EstadoReserva nuevo,
            @Param("permitidos") List<EstadoReserva> permitidos);

}
