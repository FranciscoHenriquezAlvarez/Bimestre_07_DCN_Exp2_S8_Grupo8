package com.duoc.guias.productor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
// Clase principal que inicia el microservicio productor de guias de despacho.
public class GuiasProductorApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuiasProductorApplication.class, args);
    }
}
