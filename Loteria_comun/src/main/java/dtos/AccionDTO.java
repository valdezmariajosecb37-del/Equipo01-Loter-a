/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dtos;

import com.mycompany.loteria_comun.enums.NombreAccion;
import java.io.Serializable;

/**
 *
 * @author maria
 */
public class AccionDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    
    private NombreAccion nombre;
    private Integer puntaje;
    private boolean realizada;
    
    public AccionDTO(){}

    public AccionDTO(NombreAccion nombre, Integer puntaje, boolean realizada) {
        this.nombre = nombre;
        this.puntaje = puntaje;
        this.realizada = realizada;
    }
    
    public NombreAccion getNombre(){ return nombre; }

    public void setNombre(NombreAccion nombre){ this.nombre = nombre; }
    
    public boolean isRealizada(){ return realizada; }

    public void setRealizada(boolean realizada){ this.realizada = realizada; }
    
    public Integer getPuntaje(){ return puntaje; }

    public void setPuntaje(Integer puntaje){ this.puntaje = puntaje; }
}
