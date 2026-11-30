package com.sazondebarrio.service;

import java.util.*;

/** Selecciona la capacidad suficiente con el menor excedente y menos mesas. */
final class SelectorMesas {
    record Mesa(long id, int numero, int capacidad) { }

    static List<Mesa> elegir(List<Mesa> libres, int personas) {
        if (personas < 1 || personas > 12) return List.of();
        // Una combinación mínima suficiente nunca necesita superar personas + 11,
        // ya que la capacidad máxima de una mesa es 12.
        int limite = personas + 11;
        Map<Integer, List<Mesa>> mejores = new HashMap<>();
        mejores.put(0, List.of());
        for (Mesa mesa : libres.stream().sorted(Comparator.comparingInt(Mesa::numero)).toList()) {
            for (int suma = limite - mesa.capacidad(); suma >= 0; suma--) {
                List<Mesa> anterior = mejores.get(suma);
                if (anterior == null) continue;
                int nuevaSuma = suma + mesa.capacidad();
                List<Mesa> candidata = new ArrayList<>(anterior);
                candidata.add(mesa);
                List<Mesa> actual = mejores.get(nuevaSuma);
                if (actual == null || candidata.size() < actual.size()) {
                    mejores.put(nuevaSuma, List.copyOf(candidata));
                }
            }
        }
        for (int suma = personas; suma <= limite; suma++) {
            if (mejores.containsKey(suma)) return mejores.get(suma);
        }
        return List.of();
    }
}
