package com.duoc.guias.productor.repository;

import com.duoc.guias.productor.model.GuiaDespacho;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

// Repositorio JPA utilizado para acceder a las guias de despacho.
public interface GuiaDespachoRepository extends JpaRepository<GuiaDespacho, Long> {

    List<GuiaDespacho> findByTransportistaIgnoreCaseAndFechaGuia(String transportista, LocalDate fechaGuia);
}
