package com.mycompany.loteria_dominio;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import dtos.DominioDTO;
import dtos.ErrorJugadorDTO;
import dtos.EstadoActualizadoDTO;
import dtos.IMensajeRed;
import dtos.JugadorDTO;
import dtos.PartidaDisponibleDTO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Entidad Blackboard central de la partida. Resguarda el estado compartido del juego,
 * jugadores registrados/activos, catálogo de dificultades, galería de avatares y acciones.
 */
class Partida {

    private final Galeria galeria = new Galeria();
    private final CatalogoDificultades catalogoDificultades = new CatalogoDificultades();
    private final List<Jugador> jugadores = new ArrayList<>();
    private final List<Jugador> jugadoresRegistrados = new ArrayList<>();
    private final List<Jugador> solicitudesPendientes = new ArrayList<>();
    private final List<Accion> acciones = new ArrayList<>();
    private final List<IObserverDominio> suscriptores = new ArrayList<>();
    private final AtomicLong generadorIdJugador = new AtomicLong(1L);

    private Jugador anfitrion;
    private Dificultad dificultad;
    private int maxJugadores = 4;
    private Jugador ganador;
    private IMensajeRed ultimoEvento;
    private DominioDTO dominio;
    private final Mazo mazo;
    private final MazoTirado tirado;
    private boolean terminada;
    private EstadoPartida estado = EstadoPartida.SIN_CONFIGURAR;
    private String ultimoError = "";
    private Long idJugadorError;

    public Partida() {
        this.mazo = new Mazo(CatalogoLoteria.todas());
        this.mazo.barajar();
        this.tirado = new MazoTirado();
        this.acciones.addAll(CatalogoLoteria.accionesPorDefecto());
        actualizarDominioDTO();
    }

    public Partida(List<Jugador> jugadoresIniciales) {
        this();
        if (jugadoresIniciales != null && !jugadoresIniciales.isEmpty()) {
            this.jugadores.addAll(jugadoresIniciales);
            this.jugadoresRegistrados.addAll(jugadoresIniciales);
            this.anfitrion = jugadoresIniciales.get(0);
            this.estado = EstadoPartida.EN_CURSO;
        }
        actualizarDominioDTO();
    }

    /**
     * Consulta los enlaces de avatares disponibles desde la entidad {@link Galeria}.
     */
    List<String> obtenerAvatares() {
        return galeria.obtenerAvatares();
    }

    /**
     * Verifica internamente si ya existe una partida configurada y disponible.
     */
    boolean comprobarPartida() {
        return estado != EstadoPartida.SIN_CONFIGURAR && dificultad != null;
    }

    public boolean isDisponible() {
        return estado == EstadoPartida.DISPONIBLE;
    }

    /**
     * Registra un jugador con su nombre e imagen sin asignarle carta ni emitir
     * notificaciones globales hacia otros clientes.
     *
     * @return la entidad {@link Jugador} registrada, o {@code null} si el nombre es inválido
     */
    Jugador registrarJugador(String nombre, String imagen) {
        if (nombre == null || nombre.isBlank()) {
            ultimoError = "El nombre del jugador es obligatorio.";
            actualizarDominioDTO();
            return null;
        }
        long id = generadorIdJugador.getAndIncrement();
        String nombreLimpio = nombre.trim();
        String imagenEfectiva = (imagen != null && !imagen.isBlank())
                ? imagen.trim()
                : galeria.avatarPorDefecto();

        Jugador nuevo = new Jugador(id, nombreLimpio, imagenEfectiva);
        jugadoresRegistrados.add(nuevo);
        if (this.anfitrion == null) {
            this.anfitrion = nuevo;
        }
        ultimoError = "";
        idJugadorError = null;
        actualizarDominioDTO();
        return nuevo;
    }

    /**
     * Configura la dificultad desde {@link CatalogoDificultades}, el cupo máximo (2..4)
     * y los puntajes de acciones, transicionando a {@link EstadoPartida#DISPONIBLE}
     * y emitiendo {@link PartidaDisponibleDTO} vía {@link IObserverDominio}.
     */
    void configurarPartida(Long idAnfitrion, NombreDificultad nombreDificultad,
            int maxJugadores, Map<NombreAccion, Integer> accionesMap) {
        if (estado != EstadoPartida.SIN_CONFIGURAR) {
            emitirError(idAnfitrion, "PARTIDA_YA_CONFIGURADA", "La partida ya se encuentra configurada.");
            return;
        }
        if (this.anfitrion == null || idAnfitrion == null || this.anfitrion.getId() != idAnfitrion) {
            emitirError(idAnfitrion, "NO_ES_ANFITRION", "Solo el anfitrión puede configurar la partida.");
            return;
        }
        if (maxJugadores < 2 || maxJugadores > 4) {
            emitirError(idAnfitrion, "MAX_JUGADORES_INVALIDO",
                    "La cantidad máxima de jugadores debe estar entre 2 y 4.");
            return;
        }
        Dificultad difSeleccionada = catalogoDificultades.obtenerDificultad(nombreDificultad);
        if (difSeleccionada == null) {
            emitirError(idAnfitrion, "DIFICULTAD_INVALIDA", "Debes seleccionar una dificultad válida.");
            return;
        }
        if (accionesMap == null || accionesMap.isEmpty()) {
            emitirError(idAnfitrion, "ACCIONES_INVALIDAS",
                    "Debes especificar al menos una acción con puntaje.");
            return;
        }

        List<Accion> nuevasAcciones = new ArrayList<>();
        for (Map.Entry<NombreAccion, Integer> entry : accionesMap.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null || entry.getValue() <= 0) {
                emitirError(idAnfitrion, "PUNTAJE_INVALIDO",
                        "Todas las acciones deben tener un puntaje mayor a cero.");
                return;
            }
            nuevasAcciones.add(new Accion(entry.getKey(), entry.getValue()));
        }

        this.dificultad = difSeleccionada;
        this.maxJugadores = maxJugadores;
        this.acciones.clear();
        this.acciones.addAll(nuevasAcciones);
        this.estado = EstadoPartida.DISPONIBLE;
        this.ultimoError = "";
        this.idJugadorError = null;
        actualizarDominioDTO();

        PartidaDisponibleDTO evento = new PartidaDisponibleDTO(
                true,
                this.dificultad.getNombre(),
                this.maxJugadores,
                this.anfitrion.getNombre()
        );
        notificar(evento);
    }

    private void emitirError(Long idJugador, String codigo, String mensaje) {
        this.ultimoError = mensaje;
        this.idJugadorError = idJugador;
        actualizarDominioDTO();
        notificar(new ErrorJugadorDTO(idJugador, codigo, mensaje));
    }

    /**
     * Agrega un jugador ya preparado directamente a la partida en curso (pruebas de juego).
     */
    void agregarJugadorEnCursoParaPruebas(JugadorDTO dto) {
        if (dto == null) {
            return;
        }
        long id = dto.getId() != null ? dto.getId() : generadorIdJugador.getAndIncrement();
        generadorIdJugador.updateAndGet(actual -> Math.max(actual, id + 1));
        String nombre = dto.getNombre() != null && !dto.getNombre().isBlank()
                ? dto.getNombre()
                : "Jugador " + id;
        String imagen = dto.getImagen() != null && !dto.getImagen().isBlank()
                ? dto.getImagen()
                : galeria.avatarPorDefecto();
        Carta carta = new Carta(jugadores.size() + 1, CatalogoLoteria.tablaAleatoria());
        Jugador jugador = new Jugador(id, nombre, imagen, carta);
        jugadores.add(jugador);
        jugadoresRegistrados.add(jugador);
        if (anfitrion == null) {
            anfitrion = jugador;
        }
        this.estado = EstadoPartida.EN_CURSO;
        actualizarDominioDTO();
        notificar(new EstadoActualizadoDTO(dominio));
    }

    public List<Jugador> getJugadores() {
        return jugadores;
    }

    public List<Jugador> getJugadoresRegistrados() {
        return Collections.unmodifiableList(jugadoresRegistrados);
    }

    public List<Jugador> getSolicitudesPendientes() {
        return Collections.unmodifiableList(solicitudesPendientes);
    }

    public Jugador getAnfitrion() {
        return anfitrion;
    }

    public Dificultad getDificultad() {
        return dificultad;
    }

    public int getMaxJugadores() {
        return maxJugadores;
    }

    public List<Accion> getAcciones() {
        return acciones;
    }

    public Jugador getGanador() {
        return ganador;
    }

    public boolean isTerminada() {
        return terminada;
    }

    public EstadoPartida getEstado() {
        return estado;
    }

    public IMensajeRed getUltimoEvento() {
        return ultimoEvento;
    }

    public DominioDTO obtenerEstadoActual() {
        return dominio;
    }

    public Tarjeta getUltimaTarjeta() {
        return tirado.getUltimaTarjeta();
    }

    public void suscribir(IObserverDominio s) {
        if (s != null && !suscriptores.contains(s)) {
            suscriptores.add(s);
        }
    }

    public Tarjeta sacarTarjeta() {
        if (estado != EstadoPartida.EN_CURSO) {
            return null;
        }
        if (mazo.estaVacio()) {
            terminarPartida();
            return null;
        }
        Tarjeta t = mazo.getTarjetaRandom();
        mazo.removeTarjeta(t);
        tirado.addTarjetaMazo(t);
        ultimoError = "";
        idJugadorError = null;
        actualizarDominioDTO();
        notificar(new EstadoActualizadoDTO(dominio));
        return t;
    }

    private void notificar(IMensajeRed evento) {
        this.ultimoEvento = evento;
        for (IObserverDominio s : suscriptores) {
            s.alCambiarEstado(evento);
        }
    }

    public Jugador getJugador(Long id) {
        if (id == null) {
            return null;
        }
        for (Jugador j : jugadores) {
            if (j.getId() == id) {
                return j;
            }
        }
        return null;
    }

    public void reclamarAccion(NombreAccion accion, Long idJugador) {
        Accion accionReclamada = null;
        for (Accion a : acciones) {
            if (a.getNombre() == accion) {
                accionReclamada = a;
                break;
            }
        }
        if (accionReclamada != null && !accionReclamada.isRealizada()) {
            Jugador j = getJugador(idJugador);
            if (j != null && j.reclamarAccion(accionReclamada)) {
                ultimoError = j.getNombre() + " reclamó " + accionReclamada.getNombre().getEtiqueta()
                        + " (+" + accionReclamada.getPuntaje() + " pts)";
                idJugadorError = null;
                if (accionReclamada.getNombre() == NombreAccion.LLENA) {
                    ganador = j;
                    j.setGanador();
                    terminarPartida();
                    return;
                }
            } else {
                ultimoError = "No cumples con el patrón requerido para esa jugada.";
                idJugadorError = idJugador;
            }
        } else {
            ultimoError = "Esa jugada ya fue reclamada o no está disponible.";
            idJugadorError = idJugador;
        }
        actualizarDominioDTO();
        notificar(new EstadoActualizadoDTO(dominio));
    }

    public void marcarCasilla(Long idCasilla, Long idJugador) {
        Tarjeta t = tirado.getUltimaTarjeta();
        Jugador j = getJugador(idJugador);
        if (j != null && t != null && idCasilla != null) {
            boolean exito = j.marcarCasilla(idCasilla, t);
            if (exito) {
                ultimoError = "";
                idJugadorError = null;
            } else {
                ultimoError = "La casilla seleccionada no coincide con la tarjeta cantada.";
                idJugadorError = idJugador;
            }
        } else {
            ultimoError = "Aún no hay una tarjeta cantada válida para marcar.";
            idJugadorError = idJugador;
        }
        actualizarDominioDTO();
        notificar(new EstadoActualizadoDTO(dominio));
    }

    public void terminarPartida() {
        this.terminada = true;
        this.estado = EstadoPartida.FINALIZADA;
        actualizarDominioDTO();
        notificar(new EstadoActualizadoDTO(dominio));
    }

    private void actualizarDominioDTO() {
        this.dominio = MapperDominio.aDominioDTO(this, tirado.getUltimaTarjeta(), ultimoError, terminada);
        if (this.dominio != null) {
            this.dominio.setIdJugadorError(idJugadorError);
        }
    }
}
