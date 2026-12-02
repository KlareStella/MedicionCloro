package cl.duoc.cloro.acciones.controller;

import cl.duoc.cloro.acciones.model.Accion;
import cl.duoc.cloro.acciones.repository.AccionRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/acciones")
public class AccionController {

    private final AccionRepository repo;

    public AccionController(AccionRepository repo) {
        this.repo = repo;
    }

    // READ (lista, con filtro opcional por punto)
    @GetMapping
    public List<Accion> listar(@RequestParam(required = false) Integer puntoId) {
        return puntoId == null
                ? repo.findAllByOrderByTimestampDesc()
                : repo.findByPuntoIdOrderByTimestampDesc(puntoId);
    }

    // READ (una)
    @GetMapping("/{id}")
    public Accion obtener(@PathVariable long id) {
        return buscar(id);
    }

    // CREATE
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Accion crear(@Valid @RequestBody Accion nueva) {
        nueva.setId(null); // el id lo genera la base
        return repo.save(nueva);
    }

    // UPDATE
    @PutMapping("/{id}")
    public Accion actualizar(@PathVariable long id, @Valid @RequestBody Accion datos) {
        Accion existente = buscar(id);
        existente.setPuntoId(datos.getPuntoId());
        existente.setTipo(datos.getTipo());
        existente.setDescripcion(datos.getDescripcion());
        existente.setUsuario(datos.getUsuario());
        existente.setPerfil(datos.getPerfil());
        existente.setResuelta(datos.isResuelta());
        existente.setTimestamp(datos.getTimestamp());
        existente.setFotoUri(datos.getFotoUri());
        existente.setLatitud(datos.getLatitud());
        existente.setLongitud(datos.getLongitud());
        return repo.save(existente);
    }

    // DELETE
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable long id) {
        repo.delete(buscar(id));
    }

    private Accion buscar(long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Acción " + id + " no existe"));
    }
}
