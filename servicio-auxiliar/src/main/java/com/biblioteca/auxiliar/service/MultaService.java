package com.biblioteca.auxiliar.service;

import com.biblioteca.auxiliar.dto.MultaResponse;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class MultaService {

    // Tarifa por día (en pesos) de cada sección. Está documentada en el README.
    private static final Map<String, Integer> TARIFAS = new LinkedHashMap<>();

    static {
        TARIFAS.put("Infantil", 3);
        TARIFAS.put("Juvenil", 4);
        TARIFAS.put("General", 5);
        TARIFAS.put("Referencia", 10);
    }

    /** Devuelve las tarifas configuradas (nombre de sección -> multa por día). */
    public Map<String, Integer> tarifas() {
        return Collections.unmodifiableMap(TARIFAS);
    }

    /** Calcula la multa. Devuelve vacío si la sección no existe. */
    public Optional<MultaResponse> calcular(String seccion, int diasAtraso) {
        String buscada = seccion == null ? "" : seccion.trim();
        for (Map.Entry<String, Integer> tarifa : TARIFAS.entrySet()) {
            if (tarifa.getKey().equalsIgnoreCase(buscada)) {
                int porDia = tarifa.getValue();
                return Optional.of(new MultaResponse(tarifa.getKey(), diasAtraso, porDia, porDia * diasAtraso));
            }
        }
        return Optional.empty();
    }
}
