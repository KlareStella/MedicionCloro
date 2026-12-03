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