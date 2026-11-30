package com.sazondebarrio.service;

import com.sazondebarrio.model.Categoria;
import com.sazondebarrio.model.Plato;
import com.sazondebarrio.repository.PlatoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Carta pública: solo platos disponibles. */
@Service
public class MenuService {
    private final PlatoRepository platoRepository;

    public MenuService(PlatoRepository platoRepository) {
        this.platoRepository = platoRepository;
    }

    public List<Plato> listarTodos() {
        return platoRepository.findByDisponibleTrue(Sort.by("id"));
    }

    public Map<Categoria, List<Plato>> listarPorCategoria() {
        return platoRepository.findByDisponibleTrue(Sort.by("categoria.id", "id"))
                .stream()
                .collect(Collectors.groupingBy(
                        Plato::getCategoria,
                        LinkedHashMap::new,
                        Collectors.toList()));
    }

    public List<Plato> listarDestacados() {
        return platoRepository.findByDestacadoTrueAndDisponibleTrue();
    }
}
