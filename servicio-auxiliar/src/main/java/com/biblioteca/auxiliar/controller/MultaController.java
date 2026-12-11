package com.biblioteca.auxiliar.controller;

import com.biblioteca.auxiliar.dto.MultaResponse;
import com.biblioteca.auxiliar.service.MultaService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * Servicio auxiliar: una sola responsabilidad (multas por atraso) y solo 2 endpoints.
 */
@RestController
public class MultaController {

    private final MultaService multaService;

    public MultaController(MultaService multaService) {
        this.multaService = multaService;
    }

    // GET /multa?seccion=Infantil&diasAtraso=3  ->  {"multaPorDia":3,"multaTotal":9,...}
    @GetMapping("/multa")
    public MultaResponse multa(@RequestParam String seccion,
                               @RequestParam(defaultValue = "0") int diasAtraso) {
        if (diasAtraso < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "diasAtraso no puede ser negativo");
        }
        return multaService.calcular(seccion, diasAtraso)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Sección desconocida: " + seccion + ". Secciones válidas: " + multaService.tarifas().keySet()));
    }

    // GET /tarifas  ->  {"Infantil":3,"Juvenil":4,...}
    @GetMapping("/tarifas")
    public Map<String, Integer> tarifas() {
        return multaService.tarifas();
    }
}
