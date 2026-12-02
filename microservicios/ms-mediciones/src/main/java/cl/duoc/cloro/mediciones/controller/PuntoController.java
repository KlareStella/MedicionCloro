package cl.duoc.cloro.mediciones.controller;

import cl.duoc.cloro.mediciones.model.Punto;
import cl.duoc.cloro.mediciones.repository.PuntoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/puntos")
public class PuntoController {

    private final PuntoRepository puntos;

    public PuntoController(PuntoRepository puntos) {
        this.puntos = puntos;
    }

    @GetMapping
    public List<Punto> listar() {
        return puntos.findAllByOrderByGranjaAscIdAsc();
    }

    @GetMapping("/{id}")
    public Punto obtener(@PathVariable int id) {
        return puntos.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Punto " + id + " no existe"));
    }
}
