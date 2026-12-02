package cl.duoc.cloro.acciones.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Misma estructura que AccionEntity de la app (los nombres JSON coinciden). */
@Entity
@Table(name = "acciones")
public class Accion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "El punto es obligatorio")
    @Column(name = "punto_id", nullable = false)
    private Integer puntoId;

    @NotBlank(message = "El tipo es obligatorio")
    private String tipo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 1000, message = "Máximo 1000 caracteres")
    @Column(length = 1000)
    private String descripcion;

    @NotBlank(message = "El usuario es obligatorio")
    private String usuario;

    @NotBlank(message = "El perfil es obligatorio")
    private String perfil;

    private boolean resuelta;

    // Columna distinta para evitar la palabra reservada; en el JSON sigue siendo "timestamp"
    @NotNull(message = "El timestamp es obligatorio")
    @Column(name = "marca_tiempo", nullable = false)
    private Long timestamp;

    @Column(name = "foto_uri", length = 500)
    private String fotoUri;

    private Double latitud;
    private Double longitud;

    public Accion() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getPuntoId() { return puntoId; }
    public void setPuntoId(Integer puntoId) { this.puntoId = puntoId; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public String getPerfil() { return perfil; }
    public void setPerfil(String perfil) { this.perfil = perfil; }
    public boolean isResuelta() { return resuelta; }
    public void setResuelta(boolean resuelta) { this.resuelta = resuelta; }
    public Long getTimestamp() { return timestamp; }
    public void setTimestamp(Long timestamp) { this.timestamp = timestamp; }
    public String getFotoUri() { return fotoUri; }
    public void setFotoUri(String fotoUri) { this.fotoUri = fotoUri; }
    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }
    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }
}
