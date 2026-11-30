package com.sazondebarrio.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;

/**
 * Categoría en la que se organiza el menú (tabla "categoria").
 * En el Avance 2 era un enum; ahora es una entidad para poder relacionarla
 * con los platos mediante una clave foránea.
 */
@Entity
@Table(name = "categoria")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código interno estable (ENTRADAS, FONDO, POSTRES, BEBIDAS); se usa en los ids de las pestañas. */
    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    /** Texto que se muestra al cliente. */
    @Column(nullable = false, length = 40)
    private String etiqueta;

    public Categoria() { }

    public Categoria(String codigo, String etiqueta) {
        this.codigo = codigo;
        this.etiqueta = etiqueta;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getEtiqueta() { return etiqueta; }

    // Se usa como clave del Map<Categoria, List<Plato>>, por eso se compara por id.
    @Override
    public boolean equals(Object o) {
        return o instanceof Categoria otra && id != null && Objects.equals(id, otra.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public void setEtiqueta(String etiqueta) {
        this.etiqueta = etiqueta;
    }



}
