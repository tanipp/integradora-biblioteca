package com.biblioteca.principal.client;

/** Respuesta del servicio auxiliar (solo los campos que usamos). */
public record MultaResponse(String seccion, int diasAtraso, int multaPorDia, int multaTotal) {
}
