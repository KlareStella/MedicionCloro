package cl.duoc.cloro.mediciones.controller;

import cl.duoc.cloro.mediciones.model.Medicion;
import cl.duoc.cloro.mediciones.repository.MedicionRepository;
import cl.duoc.cloro.mediciones.repository.PuntoRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/mediciones")
public class MedicionController {

    private final MedicionRepository mediciones;
    private final PuntoRepository puntos;

    public MedicionController(MedicionRepository mediciones, PuntoRepository puntos) {
        this.mediciones = mediciones;
        this.puntos = puntos;
    }

    /** Mediciones de las últimas N horas (por defecto 24), opcionalmente de un solo punto. */
    @GetMapping
    public List<Medicion> listar(@RequestParam(defaultValue = "24") int horas,
                                 @RequestParam(required = false) Integer puntoId) {
        long desde = System.currentTimeMillis() - horas * 3_600_000L;
        if (puntoId != null) {
            return mediciones.findByPuntoIdAndTimestampGreaterThanEqualOrderByTimestampDesc(puntoId, desde);
        }
        return mediciones.findByTimestampGreaterThanEqualOrderByTimestampDesc(desde);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Medicion registrar(@Valid @RequestBody Medicion nueva) {
        if (!puntos.existsById(nueva.getPuntoId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Punto " + nueva.getPuntoId() + " no existe");
        }
        if (mediciones.existsByPuntoIdAndTimestamp(nueva.getPuntoId(), nueva.getTimestamp())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una medición para ese punto y momento");
        }
        nueva.setId(null);
        return mediciones.save(nueva);
    }
}
