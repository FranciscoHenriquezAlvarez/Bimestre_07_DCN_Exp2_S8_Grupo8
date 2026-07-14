package com.duoc.guias.consumidor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
// Clase principal que inicia el microservicio consumidor de guias de despacho.
public class GuiasConsumidorApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuiasConsumidorApplication.class, args);
    }
}
