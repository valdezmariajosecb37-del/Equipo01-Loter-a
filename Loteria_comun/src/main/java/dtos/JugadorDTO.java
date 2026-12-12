/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dtos;

import java.io.Serializable;

/**
 *
 * @author maria
 */
public class JugadorDTO implements Serializable {

    private static final long serialVersionUID = 1L;
 
    private Long id;
    private String nombre;
    private String imagen;
    private boolean activo;
    private boolean ganador;
    private DetalleJugadorDTO detalle;
    
    public JugadorDTO(){}

    public JugadorDTO(Long id, String nombre, String imagen) {
        this.id = id;
        this.nombre = nombre;
        this.imagen = imagen;
    }

    public JugadorDTO(Long id, String nombre, String imagen, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.imagen = imagen;
        this.activo = activo;
    }

    public Long getId() { return id; }
    
    public void setId(Long id){ this.id = id; }
    
    public String getNombre() { return nombre; }

    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getImagen() { return imagen; }

    public void setImagen(String imagen) { this.imagen = imagen; }

    public boolean isActivo() { return activo; }

    public void setActivo(boolean activo) { this.activo = activo; }

    public boolean isGanador() { return ganador; }

    public void setGanador(boolean ganador) { this.ganador = ganador; }

    public DetalleJugadorDTO getDetalle() { return detalle; }

    public void setDetalle(DetalleJugadorDTO detalle) { this.detalle = detalle; }
}
