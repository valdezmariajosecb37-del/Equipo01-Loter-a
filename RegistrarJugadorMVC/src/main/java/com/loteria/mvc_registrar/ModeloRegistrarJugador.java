package com.loteria.mvc_registrar;

import com.loteria.mvc_registrar.IModeloRegistrarJugador;
import com.loteria.mvc_registrar.AdaptadorRed;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Modelo del subsistema MVC Registrar Jugador. Mantiene el estado local del flujo
 * sin acoplarse a DTOs ni detalles de red, delegando la comunicación en {@link AdaptadorRed}.
 */
public class ModeloRegistrarJugador implements IModeloRegistrarJugador {

    private final List<IObserverRegistrarJugador> observadores = new CopyOnWriteArrayList<>();
    private Long idJugadorLocal;
    private String nombreJugadorLocal;
    private String imagenLocal;
    private List<String> avatares = new ArrayList<>();
    private boolean partidaDisponible;
    private boolean esAnfitrion;
    private boolean listoParaSolicitarUnirse;
    private String error = "";
    private AdaptadorRed adaptadorRed;

    // Datos informativos de la partida configurada para habilitar la transición al siguiente CU
    private NombreDificultad dificultadConfigurada;
    private int maxJugadoresConfigurado = 2;
    private String anfitrionPartida;
    private Consumer<IModeloRegistrarJugador> alQuedarListo;

    public ModeloRegistrarJugador() {
    }

    public void setAdaptadorRed(AdaptadorRed adaptador) {
        this.adaptadorRed = adaptador;
    }

    /**
     * Registra un listener opcional para enlazar con el siguiente caso de uso ("Aceptar jugador").
     */
    public void setAlQuedarListo(Consumer<IModeloRegistrarJugador> alQuedarListo) {
        this.alQuedarListo = alQuedarListo;
    }

    @Override
    public void suscribir(IObserverRegistrarJugador sub) {
        if (sub != null && !observadores.contains(sub)) {
            observadores.add(sub);
        }
    }

    public void notificarSubs() {
        for (IObserverRegistrarJugador observador : observadores) {
            observador.update(this);
        }
    }

    public void iniciarRegistro() {
        if (adaptadorRed == null) {
            this.error = "No existe conexión configurada con el servidor.";
            notificarSubs();
            return;
        }
        this.error = "";
        adaptadorRed.obtenerAvatares();
    }

    public void alRecibirAvatares(List<String> avatares) {
        this.avatares = avatares != null ? new ArrayList<>(avatares) : new ArrayList<>();
        this.error = "";
        notificarSubs();
    }

    public void registrarJugador(String nombre, String imagen) {
        if (nombre == null || nombre.isBlank()) {
            this.error = "Ingresa tu nombre para registrarte.";
            notificarSubs();
            return;
        }
        if (imagen == null || imagen.isBlank()) {
            this.error = "Selecciona un avatar para tu perfil.";
            notificarSubs();
            return;
        }
        if (adaptadorRed == null) {
            this.error = "No existe conexión configurada con el servidor.";
            notificarSubs();
            return;
        }
        this.nombreJugadorLocal = nombre.trim();
        this.imagenLocal = imagen.trim();
        this.error = "";
        adaptadorRed.registrarJugador(this.nombreJugadorLocal, this.imagenLocal);
    }

    public void configurarPartida(NombreDificultad dificultad, int maxJugadores, Map<NombreAccion, Integer> acciones) {
        if (idJugadorLocal == null) {
            this.error = "Debes registrar tu perfil antes de configurar la partida.";
            notificarSubs();
            return;
        }
        if (dificultad == null) {
            this.error = "Selecciona una dificultad válida.";
            notificarSubs();
            return;
        }
        if (maxJugadores < 2 || maxJugadores > 4) {
            this.error = "La cantidad máxima de jugadores debe estar entre 2 y 4.";
            notificarSubs();
            return;
        }
        if (acciones == null || acciones.isEmpty()) {
            this.error = "Debes configurar al menos una acción.";
            notificarSubs();
            return;
        }
        for (Map.Entry<NombreAccion, Integer> entry : acciones.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null || entry.getValue() <= 0) {
                this.error = "Todos los puntajes de acciones deben ser mayores a cero.";
                notificarSubs();
                return;
            }
        }
        if (adaptadorRed == null) {
            this.error = "No existe conexión configurada con el servidor.";
            notificarSubs();
            return;
        }
        this.error = "";
        adaptadorRed.configurarPartida(idJugadorLocal, dificultad, maxJugadores, acciones);
    }

    public void alRegistrarJugador(Long idJugador, boolean partidaDisponible, boolean esAnfitrion) {
        boolean estabaListo = this.listoParaSolicitarUnirse;
        this.idJugadorLocal = idJugador;
        this.partidaDisponible = partidaDisponible;
        this.esAnfitrion = esAnfitrion;
        this.listoParaSolicitarUnirse = (idJugador != null && partidaDisponible);
        this.error = "";
        notificarSubs();

        if (!estabaListo && this.listoParaSolicitarUnirse && alQuedarListo != null) {
            alQuedarListo.accept(this);
        }
    }

    public void alConfigurarPartida(boolean disponible, NombreDificultad dificultad,
            int maxJugadores, String anfitrion) {
        boolean estabaListo = this.listoParaSolicitarUnirse;
        this.partidaDisponible = disponible;
        this.dificultadConfigurada = dificultad;
        this.maxJugadoresConfigurado = maxJugadores;
        this.anfitrionPartida = anfitrion;
        if (this.idJugadorLocal != null && disponible) {
            this.listoParaSolicitarUnirse = true;
        }
        this.error = "";
        notificarSubs();

        if (!estabaListo && this.listoParaSolicitarUnirse && alQuedarListo != null) {
            alQuedarListo.accept(this);
        }
    }

    public void alRecibirError(String mensaje) {
        this.error = mensaje != null ? mensaje : "Ocurrió un error al procesar la solicitud.";
        notificarSubs();
    }

    public void abandonar() {
        if (adaptadorRed != null) {
            adaptadorRed.desconectar();
        }
    }

    @Override
    public List<String> getAvatares() {
        return Collections.unmodifiableList(avatares);
    }

    @Override
    public Long getIdJugadorLocal() {
        return idJugadorLocal;
    }

    @Override
    public String getNombreJugadorLocal() {
        return nombreJugadorLocal;
    }

    @Override
    public String getImagenLocal() {
        return imagenLocal;
    }

    @Override
    public boolean isPartidaDisponible() {
        return partidaDisponible;
    }

    @Override
    public boolean isEsAnfitrion() {
        return esAnfitrion;
    }

    @Override
    public boolean isListoParaSolicitarUnirse() {
        return listoParaSolicitarUnirse;
    }

    @Override
    public String getError() {
        return error;
    }

    @Override
    public NombreDificultad getDificultadConfigurada() {
        return dificultadConfigurada;
    }

    @Override
    public int getMaxJugadoresConfigurado() {
        return maxJugadoresConfigurado;
    }

    @Override
    public String getAnfitrionPartida() {
        return anfitrionPartida;
    }
}
