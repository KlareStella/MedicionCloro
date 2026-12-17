package cl.duoc.cloro.model

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DtosTest {

    private val entidad = AccionEntity(
        id = 4, puntoId = 2, tipo = "Recloración", descripcion = "Se recloró el estanque",
        usuario = "ana", perfil = "SUPERVISOR", resuelta = true, timestamp = 123L,
        fotoUri = "content://foto", latitud = -33.4, longitud = -70.6
    )

    @Test fun toDtoIncluyeElIdPorDefecto() {
        assertEquals(4L, entidad.toDto().id)
    }

    @Test fun toDtoSinIdLoDejaNuloParaQueLoGenereElServidor() {
        assertNull(entidad.toDto(incluirId = false).id)
    }

    @Test fun toDtoCopiaTodosLosCampos() {
        val d = entidad.toDto()
        assertEquals(2, d.puntoId)
        assertEquals("Recloración", d.tipo)
        assertEquals("Se recloró el estanque", d.descripcion)
        assertEquals("ana", d.usuario)
        assertEquals("SUPERVISOR", d.perfil)
        assertEquals(true, d.resuelta)
        assertEquals(123L, d.timestamp)
        assertEquals("content://foto", d.fotoUri)
        assertEquals(-33.4, d.latitud!!, 0.0)
        assertEquals(-70.6, d.longitud!!, 0.0)
    }

    @Test fun toEntityConIdNuloUsaCero() {
        assertEquals(0L, entidad.toDto(incluirId = false).toEntity().id)
    }

    @Test fun idaYVueltaConservaLaEntidad() {
        assertEquals(entidad, entidad.toDto().toEntity())
    }

    @Test fun gsonLeeLaRespuestaDeOpenMeteo() {
        val json = """{"current":{"temperature_2m":24.5,"relative_humidity_2m":60}}"""
        val r = Gson().fromJson(json, ClimaRespuesta::class.java)
        assertEquals(24.5, r.current!!.temperatura!!, 0.0)
        assertEquals(60.0, r.current!!.humedad!!, 0.0)
    }

    @Test fun gsonLeeUnaAccionDelMicroservicio() {
        val json = """{"id":9,"puntoId":3,"tipo":"Correctiva","descripcion":"Ajuste","usuario":"ana",
            |"perfil":"OPERARIO","resuelta":false,"timestamp":55}""".trimMargin()
        val d = Gson().fromJson(json, AccionDto::class.java)
        assertEquals(9L, d.id)
        assertEquals(3, d.puntoId)
        assertNull(d.fotoUri)
    }
}

class UsuarioDtoTest {
    @Test fun perfilConocidoSeConvierteAlEnum() =
        org.junit.Assert.assertEquals(Perfil.ADMINISTRADOR, UsuarioDto(1, "A", "a@a.cl", "ADMINISTRADOR").perfilEnum())

    @Test fun perfilDesconocidoCaeEnOperario() =
        org.junit.Assert.assertEquals(Perfil.OPERARIO, UsuarioDto(1, "A", "a@a.cl", "XYZ").perfilEnum())

    @Test fun toSesionCopiaIdNombreCorreoYPerfil() {
        val s = UsuarioDto(7, "Ana", "ana@cloro.cl", "SUPERVISOR").toSesion()
        org.junit.Assert.assertEquals(Sesion("Ana", Perfil.SUPERVISOR, 7, "ana@cloro.cl"), s)
    }
}
