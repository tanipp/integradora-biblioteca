package com.biblioteca.auxiliar.dto;

/**
 * Respuesta del cálculo de multa por atraso.
 *
 * @param seccion      sección de la biblioteca (nombre normalizado)
 * @param diasAtraso   días de atraso recibidos
 * @param multaPorDia  tarifa diaria de la sección
 * @param multaTotal   multaPorDia * diasAtraso
 */
public record MultaResponse(String seccion, int diasAtraso, int multaPorDia, int multaTotal) {
}
