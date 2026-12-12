package com.mycompany.loteria_dominio;

/**
 * Entidad de dominio que representa a un jugador registrado o activo en la partida.
 *
 * @author nafbr
 */
class Jugador {

    private final long id;
    private final String nombre;
    private final String imagen;
    private boolean activo = true;
    private boolean ganador;
    private DetalleJugador detalle;

    /**
     * Crea un jugador registrado inicialmente sin carta asignada (alcance de Registrar Jugador).
     */
    public Jugador(long id, String nombre, String imagen) {
        this(id, nombre, imagen, null, true);
    }

    /**
     * Crea un jugador con carta asignada para participar en una partida.
     */
    public Jugador(long id, String nombre, String imagen, Carta carta) {
        this(id, nombre, imagen, carta, true);
    }

    /**
     * Crea un jugador indicando carta opcional y estado inicial activo/pendiente.
     */
    public Jugador(long id, String nombre, String imagen, Carta carta, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.imagen = imagen;
        this.activo = activo;
        if (carta != null) {
            this.detalle = new DetalleJugador(carta);
        }
    }

    /**
     * Asigna una carta al jugador cuando ingresa o selecciona tabla.
     */
    public void asignarCarta(Carta carta) {
        seleccionarCarta(carta);
    }

    public void seleccionarCarta(Carta c) {
        if (c == null) {
            return;
        }
        if (this.detalle == null) {
            this.detalle = new DetalleJugador(c);
        } else {
            this.detalle.setCarta(c);
        }
    }

    public boolean isCartaSeleccionada() {
        return detalle != null && detalle.getCarta() != null;
    }

    public boolean marcarCasilla(long idCasilla, Tarjeta t) {
        if (detalle == null) {
            return false;
        }
        return detalle.marcarCasilla(idCasilla, t);
    }

    /**
     * Intenta reclamar la acción. Funciona si nadie la ha ganado y la carta cumple la jugada.
     */
    public boolean reclamarAccion(Accion a) {
        if (detalle == null || detalle.getCarta() == null) {
            return false;
        }
        if (a.isRealized() || !detalle.getCarta().validarPosicionCasillas(a.getNombre())) {
            return false;
        }
        a.setRealizada();
        detalle.sumarPuntaje(a.getPuntaje());
        return true;
    }

    public void setGanador() {
        ganador = true;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public void activarJugador() {
        this.activo = true;
    }

    public long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getImagen() {
        return imagen;
    }

    public boolean isActivo() {
        return activo;
    }

    public boolean isGanador() {
        return ganador;
    }

    public DetalleJugador getDetalle() {
        return detalle;
    }
}
