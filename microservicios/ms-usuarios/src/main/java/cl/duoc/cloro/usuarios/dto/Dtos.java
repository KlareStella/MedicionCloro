package cl.duoc.cloro.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpos de entrada y salida de la API (los nombres JSON coinciden con los DTO de la app). */
public final class Dtos {

    private Dtos() { }

    public record RegistroRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres") String nombre,
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El correo no es válido") String correo,
            @NotBlank(message = "La clave es obligatoria")
            @Size(min = 6, max = 100, message = "La clave debe tener al menos 6 caracteres") String clave) { }

    public record LoginRequest(
            @NotBlank(message = "El correo es obligatorio") String correo,
            @NotBlank(message = "La clave es obligatoria") String clave) { }

    public record RecuperarRequest(
            @NotBlank(message = "El correo es obligatorio") String correo) { }

    public record RestablecerRequest(
            @NotBlank(message = "El correo es obligatorio") String correo,
            @NotBlank(message = "El código es obligatorio") String codigo,
            @NotBlank(message = "La nueva clave es obligatoria")
            @Size(min = 6, max = 100, message = "La clave debe tener al menos 6 caracteres") String nuevaClave) { }

    /** claveActual y nuevaClave son opcionales: solo se usan si se quiere cambiar la clave. */
    public record PerfilRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres") String nombre,
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El correo no es válido") String correo,
            String claveActual,
            String nuevaClave) { }

    public record RolRequest(@NotBlank(message = "El perfil es obligatorio") String perfil) { }

    public record UsuarioDto(Long id, String nombre, String correo, String perfil) { }

    /** En producción el código se enviaría por correo; en esta demo se devuelve en la respuesta. */
    public record RecuperacionDto(String mensaje, String codigo) { }
}
