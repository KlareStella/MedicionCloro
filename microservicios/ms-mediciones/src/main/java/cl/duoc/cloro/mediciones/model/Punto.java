package cl.duoc.cloro.mediciones.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "puntos")
public class Punto {

    @Id
    private Integer id;
    private String granja;
    private String galpon;
    private String nombre;

    public Punto() { }

    public Punto(Integer id, String granja, String galpon, String nombre) {
        this.id = id;
        this.granja = granja;
        this.galpon = galpon;
        this.nombre = nombre;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getGranja() { return granja; }
    public void setGranja(String granja) { this.granja = granja; }
    public String getGalpon() { return galpon; }
    public void setGalpon(String galpon) { this.galpon = galpon; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
}
