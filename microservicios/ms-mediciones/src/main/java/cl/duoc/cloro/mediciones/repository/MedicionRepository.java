package cl.duoc.cloro.mediciones.repository;

import cl.duoc.cloro.mediciones.model.Medicion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedicionRepository extends JpaRepository<Medicion, Long> {

    List<Medicion> findByTimestampGreaterThanEqualOrderByTimestampDesc(long desde);

    List<Medicion> findByPuntoIdAndTimestampGreaterThanEqualOrderByTimestampDesc(int puntoId, long desde);

    boolean existsByPuntoIdAndTimestamp(int puntoId, long timestamp);
}
