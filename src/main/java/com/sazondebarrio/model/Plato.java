package com.sazondebarrio.model;

import jakarta.persistence.*;

/** Plato de la carta. Precio entero en soles. */
@Entity
@Table(name = "plato")
public class Plato {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String nombre;

    @Column(nullable = false, length = 255)
    private String descripcion;

    @Column(nullable = false)
    private int precio;

    @Column(nullable = false)
    private boolean destacado;

    @Column(nullable = false)
    private boolean disponible = true;

    // Nombre de un archivo local en static/img/platos, no una URL externa.
    @Column(length = 120)
    private String imagen;

    @ManyToOne(optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    protected Plato() { }

    // Se conserva el constructor original.
    public Plato(String nombre, String descripcion, int precio,
                 Categoria categoria, boolean destacado) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.categoria = categoria;
        this.destacado = destacado;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public int getPrecio() { return precio; }
    public Categoria getCategoria() { return categoria; }
    public boolean isDestacado() { return destacado; }
    public boolean isDisponible() { return disponible; }
    public String getImagen() { return imagen; }

    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setPrecio(int precio) { this.precio = precio; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public void setDestacado(boolean destacado) { this.destacado = destacado; }
    public void setDisponible(boolean disponible) { this.disponible = disponible; }
    public void setImagen(String imagen) { this.imagen = imagen; }
}
