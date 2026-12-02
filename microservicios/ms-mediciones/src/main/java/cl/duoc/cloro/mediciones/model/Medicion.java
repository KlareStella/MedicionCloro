package cl.duoc.cloro.mediciones.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

@Entity
@Table(name = "mediciones",
        uniqueConstraints = @UniqueConstraint(columnNames = {"punto_id", "marca_tiempo"}))
public class Medicion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(name = "punto_id", nullable = false)
    private Integer puntoId;

    @NotNull
    @PositiveOrZero
    private Double nivel;

    // Se llama "timestamp" en el JSON (igual que la app); la columna evita la palabra reservada
    @NotNull
    @Column(name = "marca_tiempo", nullable = false)
    private Long timestamp;

    public Medicion() { }

    public Medicion(Integer puntoId, Double nivel, Long timestamp) {
        this.puntoId = puntoId;
        this.nivel = nivel;
        this.timestamp = timestamp;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getPuntoId() { return puntoId; }
    public void setPuntoId(Integer puntoId) { this.puntoId = puntoId; }
    public Double getNivel() { return nivel; }
    public void setNivel(Double nivel) { this.nivel = nivel; }
    public Long getTimestamp() { return timestamp; }
    public void setTimestamp(Long timestamp) { this.timestamp = timestamp; }
}
