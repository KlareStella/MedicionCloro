package cl.duoc.cloro.model

/**
 * Jerarquía de roles (IE1.3.1: clases, herencia y polimorfismo).
 * La clase base define los privilegios por defecto (ninguno) y cada rol sobrescribe los suyos.
 */
abstract class Usuario(val nombre: String) {

    abstract val perfil: Perfil

    open fun puedeModificar(accion: AccionEntity): Boolean = false
    open fun puedeRegistrarAcciones(): Boolean = false
    open fun puedeResolverDesviaciones(): Boolean = false
    open fun puedeVerResumen(): Boolean = false
    open fun puedeAdministrarUsuarios(): Boolean = false

    override fun toString(): String = "$nombre (${perfil.etiqueta})"

    companion object {
        /** Fábrica: devuelve la subclase que corresponde al perfil. */
        fun crear(perfil: Perfil, nombre: String): Usuario = when (perfil) {
            Perfil.OPERARIO -> Operario(nombre)
            Perfil.SUPERVISOR -> Supervisor(nombre)
            Perfil.JEFATURA -> Jefatura(nombre)
            Perfil.ADMINISTRADOR -> Administrador(nombre)
        }
    }
}

/** Registra controles y acciones; solo modifica los registros que él mismo creó. */
class Operario(nombre: String) : Usuario(nombre) {
    override val perfil: Perfil get() = Perfil.OPERARIO
    override fun puedeModificar(accion: AccionEntity) = accion.usuario == nombre
    override fun puedeRegistrarAcciones() = true
}

/** Modifica cualquier registro y es el único que puede cerrar una desviación. */
class Supervisor(nombre: String) : Usuario(nombre) {
    override val perfil: Perfil get() = Perfil.SUPERVISOR
    override fun puedeModificar(accion: AccionEntity) = true
    override fun puedeRegistrarAcciones() = true
    override fun puedeResolverDesviaciones() = true
    override fun puedeVerResumen() = true
}

/** Solo consulta: resumen e históricos. */
class Jefatura(nombre: String) : Usuario(nombre) {
    override val perfil: Perfil get() = Perfil.JEFATURA
    override fun puedeVerResumen() = true
}

/** Gestiona las cuentas (cambiar roles, eliminar usuarios) y consulta el resumen. */
class Administrador(nombre: String) : Usuario(nombre) {
    override val perfil: Perfil get() = Perfil.ADMINISTRADOR
    override fun puedeVerResumen() = true
    override fun puedeAdministrarUsuarios() = true
}
