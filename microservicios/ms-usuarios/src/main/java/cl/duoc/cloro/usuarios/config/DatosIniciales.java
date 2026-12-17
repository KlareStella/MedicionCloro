package cl.duoc.cloro.usuarios.config;

import cl.duoc.cloro.usuarios.model.Perfil;
import cl.duoc.cloro.usuarios.model.Usuario;
import cl.duoc.cloro.usuarios.repository.UsuarioRepository;
import cl.duoc.cloro.usuarios.service.ClaveService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Usuarios de demostración (uno por rol) para poder probar la app desde el primer arranque. */
@Component
public class DatosIniciales implements CommandLineRunner {

    private final UsuarioRepository repo;
    private final ClaveService claves;

    public DatosIniciales(UsuarioRepository repo, ClaveService claves) {
        this.repo = repo;
        this.claves = claves;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) return;
        crear("Admin Cloro", "admin@cloro.cl", "Admin123", Perfil.ADMINISTRADOR);
        crear("Luis Operario", "operario@cloro.cl", "Operario1", Perfil.OPERARIO);
        crear("Ana Supervisora", "supervisor@cloro.cl", "Super123", Perfil.SUPERVISOR);
        crear("Marta Jefatura", "jefatura@cloro.cl", "Jefa1234", Perfil.JEFATURA);
    }

    private void crear(String nombre, String correo, String clave, Perfil perfil) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(correo);
        String sal = claves.nuevaSal();
        u.setClaveSal(sal);
        u.setClaveHash(claves.hash(clave, sal));
        u.setPerfil(perfil);
        repo.save(u);
    }
}
