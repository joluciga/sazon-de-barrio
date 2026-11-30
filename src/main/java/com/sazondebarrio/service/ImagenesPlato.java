package com.sazondebarrio.service;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

@Component
public class ImagenesPlato {
    private static final Pattern NOMBRE_VALIDO =
            Pattern.compile("[a-zA-Z0-9][a-zA-Z0-9_-]{0,99}\\.(?i:jpg|jpeg|png|webp)");

    private final List<String> archivos;

    public ImagenesPlato(ResourcePatternResolver recursos) throws IOException {
        archivos = Arrays.stream(recursos.getResources("classpath*:/static/img/platos/*"))
                .filter(Resource::isReadable)
                .map(Resource::getFilename)
                .filter(Objects::nonNull)
                .filter(nombre -> NOMBRE_VALIDO.matcher(nombre).matches())
                .distinct()
                .sorted()
                .toList();
    }

    public List<String> listar() {
        return archivos;
    }

    public boolean existe(String nombre) {
        return nombre != null && archivos.contains(nombre);
    }
}
