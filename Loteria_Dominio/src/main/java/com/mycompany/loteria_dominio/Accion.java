package com.mycompany.loteria_dominio;

import com.mycompany.loteria_comun.enums.NombreAccion;

/**
 * Una jugada reclamable de la partida. La gana el primero que la reclame.
 *
 * @author nafbr
 */
class Accion {

    private final NombreAccion nombre;
    private final Integer puntaje;
    private Boolean realizada;

    public Accion(NombreAccion nombre, int puntaje) {
        this.nombre = nombre;
        this.puntaje = puntaje;
        this.realizada = false;
    }

    public NombreAccion getNombre() {
        return nombre;
    }

    public int getPuntaje() {
        return puntaje != null ? puntaje : 0;
    }

    public boolean isRealizada() {
        return Boolean.TRUE.equals(realizada);
    }

    public void setRealizada(boolean realizada) {
        this.realizada = realizada;
    }

    /** Alias compatible para código existente en el dominio. */
    public boolean isRealized() {
        return isRealizada();
    }

    /** Alias compatible para código existente en el dominio. */
    public void setRealizada() {
        setRealizada(true);
    }
}
