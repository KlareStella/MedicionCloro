package cl.duoc.cloro.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelosTest {

    // ---- Rangos ----
    @Test fun nivelDentroDeRangoEsNormal() = assertEquals(Estado.NORMAL, Rangos.estadoDe(0.9))
    @Test fun limiteInferiorNormal() = assertEquals(Estado.NORMAL, Rangos.estadoDe(0.3))
    @Test fun limiteSuperiorNormal() = assertEquals(Estado.NORMAL, Rangos.estadoDe(1.5))
    @Test fun nivelBajoEsAdvertencia() = assertEquals(Estado.ADVERTENCIA, Rangos.estadoDe(0.25))
    @Test fun nivelAltoEsAdvertencia() = assertEquals(Estado.ADVERTENCIA, Rangos.estadoDe(1.8))
    @Test fun nivelMuyBajoEsCritico() = assertEquals(Estado.CRITICO, Rangos.estadoDe(0.1))
    @Test fun nivelMuyAltoEsCritico() = assertEquals(Estado.CRITICO, Rangos.estadoDe(2.5))

    // ---- Sesion.puedeModificar ----
    private fun accionDe(usuario: String) = AccionEntity(
        puntoId = 1, tipo = "Control de cloro", descripcion = "Descripción de prueba",
        usuario = usuario, perfil = "OPERARIO", resuelta = false, timestamp = 0L
    )

    @Test fun supervisorModificaCualquierAccion() =
        assertTrue(Sesion("ana", Perfil.SUPERVISOR).puedeModificar(accionDe("otro")))

    @Test fun operarioModificaSoloLasSuyas() {
        val s = Sesion("luis", Perfil.OPERARIO)
        assertTrue(s.puedeModificar(accionDe("luis")))
        assertFalse(s.puedeModificar(accionDe("otro")))
    }

    @Test fun jefaturaSoloConsulta() =
        assertFalse(Sesion("jefa", Perfil.JEFATURA).puedeModificar(accionDe("jefa")))
}
class RolesTest {

    private fun accionDe(usuario: String) = AccionEntity(
        puntoId = 1, tipo = "Control de cloro", descripcion = "Descripción de prueba",
        usuario = usuario, perfil = "OPERARIO", resuelta = false, timestamp = 0L
    )

    @Test fun laFabricaDevuelveLaSubclaseDelPerfil() {
        assertTrue(Usuario.crear(Perfil.OPERARIO, "a") is Operario)
        assertTrue(Usuario.crear(Perfil.SUPERVISOR, "a") is Supervisor)
        assertTrue(Usuario.crear(Perfil.JEFATURA, "a") is Jefatura)
        assertTrue(Usuario.crear(Perfil.ADMINISTRADOR, "a") is Administrador)
    }

    @Test fun cadaSubclaseReportaSuPerfil() {
        Perfil.entries.forEach { assertEquals(it, Usuario.crear(it, "x").perfil) }
    }

    @Test fun administradorSoloAdministraUsuariosYVeResumen() {
        val admin = Administrador("root")
        assertTrue(admin.puedeAdministrarUsuarios())
        assertTrue(admin.puedeVerResumen())
        assertFalse(admin.puedeRegistrarAcciones())
        assertFalse(admin.puedeModificar(accionDe("root")))
    }

    @Test fun soloElAdministradorAdministraUsuarios() {
        listOf(Perfil.OPERARIO, Perfil.SUPERVISOR, Perfil.JEFATURA).forEach {
            assertFalse(Usuario.crear(it, "x").puedeAdministrarUsuarios())
        }
    }

    @Test fun privilegiosDeOperarioSupervisorYJefatura() {
        assertTrue(Operario("a").puedeRegistrarAcciones())
        assertFalse(Operario("a").puedeVerResumen())
        assertTrue(Supervisor("a").puedeResolverDesviaciones())
        assertFalse(Operario("a").puedeResolverDesviaciones())
        assertFalse(Jefatura("a").puedeRegistrarAcciones())
        assertTrue(Jefatura("a").puedeVerResumen())
    }

    @Test fun sesionDelegaLosPrivilegiosEnElRol() {
        val s = Sesion("ana", Perfil.SUPERVISOR, id = 3, correo = "ana@cloro.cl")
        assertTrue(s.puedeResolverDesviaciones())
        assertTrue(s.puedeVerResumen())
        assertFalse(s.puedeAdministrarUsuarios())
        assertTrue(Sesion("root", Perfil.ADMINISTRADOR).puedeAdministrarUsuarios())
    }

    @Test fun toStringIncluyeNombreYEtiquetaDelPerfil() =
        assertEquals("Luis (Operario)", Operario("Luis").toString())
}
