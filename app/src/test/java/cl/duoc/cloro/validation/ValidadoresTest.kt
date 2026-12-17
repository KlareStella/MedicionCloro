package cl.duoc.cloro.validation

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadoresTest {
    @Test fun nombreCortoEsInvalido() = assertNotNull(Validadores.nombre("Al"))
    @Test fun nombreValido() = assertNull(Validadores.nombre("Klare"))

    @Test fun correoSinArrobaEsInvalido() = assertNotNull(Validadores.correo("operario.cloro.cl"))
    @Test fun correoVacioEsInvalido() = assertNotNull(Validadores.correo(""))
    @Test fun correoValido() = assertNull(Validadores.correo("operario@cloro.cl"))

    @Test fun claveCortaEsInvalida() = assertNotNull(Validadores.clave("ab1"))
    @Test fun claveSinNumeroEsInvalida() = assertNotNull(Validadores.clave("abcdefg"))
    @Test fun claveValida() = assertNull(Validadores.clave("abc123"))

    @Test fun terminosNoAceptadosEsInvalido() = assertNotNull(Validadores.terminos(false))
    @Test fun terminosAceptadosEsValido() = assertNull(Validadores.terminos(true))

    @Test fun descripcionCortaEsInvalida() = assertNotNull(Validadores.descripcion("corta"))
    @Test fun descripcionValida() = assertNull(Validadores.descripcion("Se ajustó la dosificación del clorador"))

    @Test fun claveLoginVaciaEsInvalida() = assertNotNull(Validadores.claveLogin(""))
    @Test fun claveLoginConTextoEsValida() = assertNull(Validadores.claveLogin("x"))

    @Test fun clavesDistintasNoCoinciden() = assertNotNull(Validadores.claveRepetida("abc123", "abc124"))
    @Test fun clavesIgualesCoinciden() = assertNull(Validadores.claveRepetida("abc123", "abc123"))

    @Test fun claveNuevaOpcionalVaciaEsValida() = assertNull(Validadores.claveNuevaOpcional(""))
    @Test fun claveNuevaOpcionalCortaEsInvalida() = assertNotNull(Validadores.claveNuevaOpcional("a1"))
    @Test fun claveNuevaOpcionalValida() = assertNull(Validadores.claveNuevaOpcional("abc123"))

    @Test fun cambiarClaveExigeLaActual() = assertNotNull(Validadores.claveActualSiCambia("abc123", ""))
    @Test fun sinCambioDeClaveNoExigeLaActual() = assertNull(Validadores.claveActualSiCambia("", ""))
    @Test fun cambiarClaveConActualEsValido() = assertNull(Validadores.claveActualSiCambia("abc123", "vieja1"))

    @Test fun codigoDeSeisDigitosEsValido() = assertNull(Validadores.codigo("123456"))
    @Test fun codigoConLetrasEsInvalido() = assertNotNull(Validadores.codigo("12a456"))
    @Test fun codigoCortoEsInvalido() = assertNotNull(Validadores.codigo("123"))
}
