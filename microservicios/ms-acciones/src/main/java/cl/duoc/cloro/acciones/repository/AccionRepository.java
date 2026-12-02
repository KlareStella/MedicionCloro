package cl.duoc.cloro.acciones.repository;

import cl.duoc.cloro.acciones.model.Accion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccionRepository extends JpaRepository<Accion, Long> {

    List<Accion> findAllByOrderByTimestampDesc();

    List<Accion> findByPuntoIdOrderByTimestampDesc(int puntoId);
}
