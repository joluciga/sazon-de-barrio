package com.sazondebarrio.service;

import com.sazondebarrio.model.Categoria;
import com.sazondebarrio.model.Plato;
import com.sazondebarrio.repository.PlatoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class PlatoService {
    private final PlatoRepository platoRepository;
    private final CategoriaService categoriaService;
    private final ImagenesPlato imagenes;

    public PlatoService(PlatoRepository platoRepository, CategoriaService categoriaService, ImagenesPlato imagenes) {
        this.platoRepository = platoRepository;
        this.categoriaService = categoriaService;
        this.imagenes = imagenes;
    }

    public List<Plato> listar() {
        return platoRepository.findAllByOrderByIdAsc();
    }

    public Plato buscarPorId(Long id) {
        return platoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("El plato no existe."));
    }

    @Transactional
    public void registrar(String nombre, String descripcion, String precio,
                          Long categoriaId, boolean destacado, boolean disponible, String imagen) {
        nombre = nombre.trim();
        descripcion = descripcion.trim();
        int valor = validarDatos(nombre, descripcion, precio);
        if (platoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new IllegalArgumentException("Ya existe un plato con ese nombre.");
        }
        Categoria categoria = categoriaService.buscarPorId(categoriaId);
        Plato plato = new Plato(nombre, descripcion, valor, categoria, destacado && disponible);
        plato.setDisponible(disponible);
        plato.setImagen(validarImagen(imagen));
        platoRepository.saveAndFlush(plato);
    }

    @Transactional
    public void actualizar(Long id, String nombre, String descripcion, String precio,
                           Long categoriaId, boolean destacado, boolean disponible, String imagen) {
        Plato plato = buscarPorId(id);
        nombre = nombre.trim();
        descripcion = descripcion.trim();
        int valor = validarDatos(nombre, descripcion, precio);
        if (platoRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new IllegalArgumentException("Ya existe otro plato con ese nombre.");
        }
        Categoria categoria = categoriaService.buscarPorId(categoriaId);
        String archivo = Objects.equals(imagen, plato.getImagen()) ? plato.getImagen() : validarImagen(imagen);
        plato.setNombre(nombre);
        plato.setDescripcion(descripcion);
        plato.setPrecio(valor);
        plato.setCategoria(categoria);
        plato.setDisponible(disponible);
        plato.setDestacado(destacado && disponible);
        plato.setImagen(archivo);
        platoRepository.saveAndFlush(plato);
    }

    @Transactional
    public void eliminar(Long id) {
        Plato plato = buscarPorId(id);
        platoRepository.delete(plato);
        platoRepository.flush();
    }

    private int validarDatos(String nombre, String descripcion, String precio) {
        if (nombre.length() < 2 || nombre.length() > 80) {
            throw new IllegalArgumentException("El nombre debe tener entre 2 y 80 caracteres.");
        }
        if (descripcion.isBlank() || descripcion.length() > 255) {
            throw new IllegalArgumentException("La descripción es obligatoria y admite hasta 255 caracteres.");
        }
        try {
            int valor = Integer.parseInt(precio.trim());
            if (valor <= 0) throw new NumberFormatException();
            return valor;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El precio debe ser un número entero mayor que cero.");
        }
    }

    private String validarImagen(String imagen) {
        if (imagen == null || imagen.isBlank()) return null;
        String archivo = imagen.trim();
        if (!imagenes.existe(archivo)) {
            throw new IllegalArgumentException("Selecciona una imagen del catálogo de fotos.");
        }
        return archivo;
    }
}
