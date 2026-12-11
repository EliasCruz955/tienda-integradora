package com.example.productos.dto;

public record DiscountResponse(
        Double precio,
        String categoria,
        Integer porcentaje,
        Double precioFinal
) {
}