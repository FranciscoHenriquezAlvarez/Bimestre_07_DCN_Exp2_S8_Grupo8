package com.duoc.guias.consumidor.repository;

import com.duoc.guias.consumidor.model.GuiaDespachoMq;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// Repositorio JPA usado para consultar mensajes procesados y con error.
public interface GuiaDespachoMqRepository extends JpaRepository<GuiaDespachoMq, Long> {

    List<GuiaDespachoMq> findByEstadoProcesamientoOrderByFechaProcesamientoDesc(String estadoProcesamiento);
}
