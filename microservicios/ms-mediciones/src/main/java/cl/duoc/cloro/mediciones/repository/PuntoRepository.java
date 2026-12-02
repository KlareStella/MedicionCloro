package cl.duoc.cloro.mediciones.repository;

import cl.duoc.cloro.mediciones.model.Punto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PuntoRepository extends JpaRepository<Punto, Integer> {
    List<Punto> findAllByOrderByGranjaAscIdAsc();
}
