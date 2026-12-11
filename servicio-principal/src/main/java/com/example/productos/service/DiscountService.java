package com.example.productos.service;

import com.example.productos.dto.DiscountResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Service
public class DiscountService {

    private final RestTemplate restTemplate;

    @Value("${aux.url}")
    private String auxUrl;

    public DiscountService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public DiscountResponse calculate(
            Double price, String category) {

        try {

            URI uri = UriComponentsBuilder
                    .fromUriString(auxUrl)
                    .path("/api/descuento")
                    .queryParam("precio", "{precio}")
                    .queryParam("categoria", "{categoria}")
                    .encode()
                    .buildAndExpand(price, category)
                    .toUri();

            return restTemplate.getForObject(
                    uri,
                    DiscountResponse.class
            );

        } catch (RestClientException |
                 IllegalArgumentException e) {

            System.out.println(
                    "Servicio de descuentos no disponible"
            );

            return null;
        }
    }
}
