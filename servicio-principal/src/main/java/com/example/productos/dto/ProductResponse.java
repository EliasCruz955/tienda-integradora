package com.example.productos.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProductResponse(
        Long id,
        String name,
        Double price,
        int stock,
        Long categoryId,
        String categoryName,
        Integer porcentajeDescuento,
        Double precioFinal
) {
}