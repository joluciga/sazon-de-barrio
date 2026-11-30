package com.sazondebarrio.model;

import jakarta.persistence.*;

@Entity
@Table(name = "mesa")
public class Mesa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private int numero;

    @Column(nullable = false)
    private int capacidad;

    @Column(nullable = false)
    private boolean activa = true;

    protected Mesa() { }

    public Mesa(int numero, int capacidad) {
        this.numero = numero;
        this.capacidad = capacidad;
    }

    public Long getId() { return id; }
    public int getNumero() { return numero; }
    public int getCapacidad() { return capacidad; }
    public boolean isActiva() { return activa; }
    public void setCapacidad(int capacidad) { this.capacidad = capacidad; }
    public void setActiva(boolean activa) { this.activa = activa; }
}
