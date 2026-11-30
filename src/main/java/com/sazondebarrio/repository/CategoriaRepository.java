
package com.sazondebarrio.repository;

import com.sazondebarrio.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoriaRepository
        extends JpaRepository<Categoria, Long> {

    List<Categoria> findAllByOrderByIdAsc();

    boolean existsByCodigo(String codigo);

    boolean existsByEtiquetaIgnoreCase(String etiqueta);

    boolean existsByEtiquetaIgnoreCaseAndIdNot(
            String etiqueta, Long id);

    @Query(value = """
        SELECT COUNT(*)
        FROM plato
        WHERE categoria_id = :id
        """, nativeQuery = true)
    long contarPlatos(@Param("id") Long id);
}
