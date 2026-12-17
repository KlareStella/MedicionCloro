package cl.duoc.cloro.usuarios.controller;

import cl.duoc.cloro.usuarios.dto.Dtos.LoginRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.PerfilRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.RecuperacionDto;
import cl.duoc.cloro.usuarios.dto.Dtos.RecuperarRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.RegistroRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.RestablecerRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.RolRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.UsuarioDto;
import cl.duoc.cloro.usuarios.model.Perfil;
import cl.duoc.cloro.usuarios.model.Usuario;
import cl.duoc.cloro.usuarios.repository.UsuarioRepository;
import cl.duoc.cloro.usuarios.service.ClaveService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private static final long VIGENCIA_CODIGO_MS = 10 * 60 * 1000L;

    private final UsuarioRepository repo;
    private final ClaveService claves;

    public UsuarioController(UsuarioRepository repo, ClaveService claves) {
        this.repo = repo;
        this.claves = claves;
    }

    // ---- Registro: siempre crea un OPERARIO; solo un administrador puede subir de rol ----
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto registro(@Valid @RequestBody RegistroRequest req) {
        String correo = req.correo().trim().toLowerCase();
        if (repo.existsByCorreoIgnoreCase(correo)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }
        Usuario u = new Usuario();
        u.setNombre(req.nombre().trim());
        u.setCorreo(correo);
        asignarClave(u, req.clave());
        u.setPerfil(Perfil.OPERARIO);
        return aDto(repo.save(u));
    }

    // ---- Login ----
    @PostMapping("/login")
    public UsuarioDto login(@Valid @RequestBody LoginRequest req) {
        Usuario u = repo.findByCorreoIgnoreCase(req.correo().trim())
                .filter(x -> claves.coincide(req.clave(), x.getClaveSal(), x.getClaveHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Correo o clave incorrectos"));
        return aDto(u);
    }

    // ---- Recuperación de clave (2 pasos) ----
    @PostMapping("/recuperar")
    public RecuperacionDto recuperar(@Valid @RequestBody RecuperarRequest req) {
        Usuario u = repo.findByCorreoIgnoreCase(req.correo().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No existe una cuenta con ese correo"));
        String codigo = claves.nuevoCodigo();
        u.setCodigoRecuperacion(codigo);
        u.setCodigoExpira(System.currentTimeMillis() + VIGENCIA_CODIGO_MS);
        repo.save(u);
        return new RecuperacionDto("Código generado (vigente 10 minutos)", codigo);
    }

    @PostMapping("/restablecer")
    public UsuarioDto restablecer(@Valid @RequestBody RestablecerRequest req) {
        Usuario u = repo.findByCorreoIgnoreCase(req.correo().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No existe una cuenta con ese correo"));
        boolean vigente = u.getCodigoRecuperacion() != null
                && u.getCodigoExpira() != null
                && u.getCodigoExpira() >= System.currentTimeMillis();
        if (!vigente || !u.getCodigoRecuperacion().equals(req.codigo().trim())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El código es incorrecto o expiró");
        }
        asignarClave(u, req.nuevaClave());
        u.setCodigoRecuperacion(null); // el código sirve una sola vez
        u.setCodigoExpira(null);
        return aDto(repo.save(u));
    }

    // ---- Perfil ----
    @GetMapping("/{id}")
    public UsuarioDto obtener(@PathVariable long id) {
        return aDto(buscar(id));
    }

    @PutMapping("/{id}")
    public UsuarioDto actualizarPerfil(@PathVariable long id, @Valid @RequestBody PerfilRequest req) {
        Usuario u = buscar(id);
        String correo = req.correo().trim().toLowerCase();
        repo.findByCorreoIgnoreCase(correo).ifPresent(otro -> {
            if (!otro.getId().equals(u.getId())) {
                throw new ApiException(HttpStatus.CONFLICT, "Ese correo ya está en uso");
            }
        });
        if (req.nuevaClave() != null && !req.nuevaClave().isBlank()) {
            if (req.nuevaClave().length() < 6) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "La clave debe tener al menos 6 caracteres");
            }
            if (req.claveActual() == null
                    || !claves.coincide(req.claveActual(), u.getClaveSal(), u.getClaveHash())) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "La clave actual no es correcta");
            }
            asignarClave(u, req.nuevaClave());
        }
        u.setNombre(req.nombre().trim());
        u.setCorreo(correo);
        return aDto(repo.save(u));
    }

    // ---- Administración (solo rol ADMINISTRADOR, identificado con el header X-Admin-Id) ----
    @GetMapping
    public List<UsuarioDto> listar(@RequestHeader(value = "X-Admin-Id", required = false) Long adminId) {
        exigirAdmin(adminId);
        return repo.findAllByOrderByNombreAsc().stream().map(this::aDto).toList();
    }

    @PutMapping("/{id}/rol")
    public UsuarioDto cambiarRol(@PathVariable long id,
                                 @RequestHeader(value = "X-Admin-Id", required = false) Long adminId,
                                 @Valid @RequestBody RolRequest req) {
        exigirAdmin(adminId);
        Perfil nuevo;
        try {
            nuevo = Perfil.valueOf(req.perfil().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Perfil desconocido: " + req.perfil());
        }
        Usuario u = buscar(id);
        if (u.getId().equals(adminId) && nuevo != Perfil.ADMINISTRADOR) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No puedes quitarte tu propio rol de administrador");
        }
        u.setPerfil(nuevo);
        return aDto(repo.save(u));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable long id,
                         @RequestHeader(value = "X-Admin-Id", required = false) Long adminId) {
        exigirAdmin(adminId);
        if (adminId != null && adminId == id) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No puedes eliminar tu propia cuenta");
        }
        repo.delete(buscar(id));
    }

    // ---- Auxiliares ----
    private void exigirAdmin(Long adminId) {
        boolean esAdmin = adminId != null && repo.findById(adminId)
                .map(u -> u.getPerfil() == Perfil.ADMINISTRADOR).orElse(false);
        if (!esAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo un administrador puede realizar esta acción");
        }
    }

    private Usuario buscar(long id) {
        return repo.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Usuario " + id + " no existe"));
    }

    private void asignarClave(Usuario u, String clave) {
        String sal = claves.nuevaSal();
        u.setClaveSal(sal);
        u.setClaveHash(claves.hash(clave, sal));
    }

    private UsuarioDto aDto(Usuario u) {
        return new UsuarioDto(u.getId(), u.getNombre(), u.getCorreo(), u.getPerfil().name());
    }
}
