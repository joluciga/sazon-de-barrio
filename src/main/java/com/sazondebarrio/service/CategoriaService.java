
package com.sazondebarrio.service;

import com.sazondebarrio.model.Categoria;
import com.sazondebarrio.repository.CategoriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaService(
            CategoriaRepository categoriaRepository) {

        this.categoriaRepository = categoriaRepository;
    }

    // LISTAR CATEGORÍAS

    public List<Categoria> listar() {
        return categoriaRepository.findAllByOrderByIdAsc();
    }

    // BUSCAR POR ID

    public Categoria buscarPorId(Long id) {

        return categoriaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La categoría no existe."));
    }

    // CONTAR PLATOS ASOCIADOS

    public long contarPlatos(Long id) {
        return categoriaRepository.contarPlatos(id);
    }

    // REGISTRAR CATEGORÍA

    @Transactional
    public void registrar(String etiqueta) {

        etiqueta = etiqueta.trim();

        validarEtiqueta(etiqueta);

        if (categoriaRepository.existsByEtiquetaIgnoreCase(etiqueta)) {
            throw new IllegalArgumentException(
                    "Ya existe una categoría con ese nombre.");
        }

        String codigo = generarCodigo(etiqueta);

        Categoria categoria = new Categoria(codigo, etiqueta);

        categoriaRepository.save(categoria);
    }

    // GENERAR CÓDIGO AUTOMÁTICAMENTE

    private String generarCodigo(String etiqueta) {

        String base = Normalizer.normalize(
                        etiqueta, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "");

        if (base.isEmpty()) {
            throw new IllegalArgumentException(
                    "El nombre debe contener letras o números.");
        }

        if (base.length() > 20) {
            base = base.substring(0, 20)
                    .replaceAll("_+$", "");
        }

        String codigo = base;

        int numero = 2;

        while (categoriaRepository.existsByCodigo(codigo)) {

            String sufijo = "_" + numero;

            int longitud = Math.min(
                    base.length(), 20 - sufijo.length());

            codigo = base.substring(0, longitud)
                    .replaceAll("_+$", "") + sufijo;

            numero++;
        }

        return codigo;
    }

    // ACTUALIZAR CATEGORÍA

    @Transactional
    public void actualizar(Long id, String etiqueta) {

        Categoria categoria = buscarPorId(id);

        etiqueta = etiqueta.trim();

        validarEtiqueta(etiqueta);

        if (categoriaRepository
                .existsByEtiquetaIgnoreCaseAndIdNot(etiqueta, id)) {

            throw new IllegalArgumentException(
                    "Ya existe otra categoría con ese nombre.");
        }

        categoria.setEtiqueta(etiqueta);

        categoriaRepository.save(categoria);
    }

    // ELIMINAR CATEGORÍA

    @Transactional
    public void eliminar(Long id) {

        Categoria categoria = buscarPorId(id);

        if (categoriaRepository.contarPlatos(id) > 0) {

            throw new IllegalArgumentException(
                    "No puedes eliminar esta categoría porque tiene platos asociados.");
        }

        categoriaRepository.delete(categoria);
        categoriaRepository.flush();
    }

    // VALIDAR NOMBRE

    private void validarEtiqueta(String etiqueta) {

        if (etiqueta.length() < 2 || etiqueta.length() > 40) {

            throw new IllegalArgumentException(
                    "El nombre debe tener entre 2 y 40 caracteres.");
        }
    }
}
