package com.mycompany.loteria_dominio;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import com.mycompany.loteria_comun.enums.TipoMensaje;
import dtos.CartaDTO;
import dtos.CatalogoCartasDTO;
import dtos.DominioDTO;
import dtos.JugadorDTO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Entidad Blackboard central de la partida. Resguarda el estado compartido del juego,
 * catálogo de cartas, galería de avatares en red, dificultades y acciones.
 */
class Partida {

    private final Galeria galeria = new Galeria();
    private final CatalogoDificultades catalogoDificultades = new CatalogoDificultades();
    private final List<Jugador> jugadores = new ArrayList<>();
    private final List<Jugador> jugadoresRegistrados = new ArrayList<>();
    private final List<Jugador> solicitudesPendientes = new ArrayList<>();
    private final List<Accion> acciones = new ArrayList<>();
    private final List<IObserverDominio> suscriptores = new CopyOnWriteArrayList<>();
    private final AtomicLong generadorIdJugador = new AtomicLong(1L);

    private Jugador anfitrion;
    private Dificultad dificultad;
    private int maxJugadores = 4;
    private Jugador ganador;
    private DominioDTO dominio;
    private final Mazo mazo;
    private final MazoTirado tirado;
    private boolean terminada;
    private boolean iniciada;
    private EstadoPartida estado = EstadoPartida.SIN_CONFIGURAR;
    private String ultimoError = "";
    private String ultimoCodigoError;
    private Long idJugadorError;
    private final CatalogoCartas cartas;

    public Partida() {
        List<Tarjeta> tarjetas = CatalogoLoteria.todas();
        this.mazo = new Mazo(tarjetas);
        this.mazo.barajar();
        this.cartas = new CatalogoCartas(tarjetas);
        this.tirado = new MazoTirado();
        this.acciones.addAll(CatalogoLoteria.accionesPorDefecto());
        actualizarDominioDTO();
    }

    public Partida(int maxJugadores) {
        this();
        this.maxJugadores = maxJugadores > 0 ? maxJugadores : 4;
        this.estado = EstadoPartida.DISPONIBLE;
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

    List<String> obtenerAvatares() {
        return galeria.obtenerAvatares();
    }

    boolean comprobarPartida() {
        return dificultad != null
                && (estado == EstadoPartida.DISPONIBLE || estado == EstadoPartida.EN_CURSO);
    }

    public boolean isDisponible() {
        return estado == EstadoPartida.DISPONIBLE;
    }

    /**
     * Indica si la partida aún acepta solicitudes de ingreso (CU 2).
     */
    public synchronized boolean validarPartidaDisponible() {
        return !iniciada
                && !terminada
                && (estado == EstadoPartida.DISPONIBLE || estado == EstadoPartida.SELECCIONANDO_CARTAS)
                && jugadores.size() < maxJugadores;
    }

    /**
     * Registra el perfil de un jugador sin asignarle carta ni notificar globalmente.
     */
    synchronized Jugador registrarJugador(String nombre, String imagen) {
        if (nombre == null || nombre.isBlank()) {
            ultimoError = "El nombre del jugador es obligatorio.";
            actualizarDominioDTO();
            return null;
        }
        long id = siguienteIdUnico();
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
        ultimoCodigoError = null;
        idJugadorError = null;
        actualizarDominioDTO();
        return nuevo;
    }

    /**
     * Configura dificultad, máximo de jugadores y puntajes de acciones para habilitar la partida.
     */
    synchronized void configurarPartida(Long idAnfitrion, NombreDificultad nombreDificultad,
            int maxJugadores, Map<NombreAccion, Integer> accionesMap) {
        if (dificultad != null || (estado != EstadoPartida.SIN_CONFIGURAR && estado != EstadoPartida.SELECCIONANDO_CARTAS)) {
            emitirErrorJugador(idAnfitrion, "PARTIDA_YA_CONFIGURADA", "La partida ya se encuentra configurada.");
            return;
        }
        if (this.anfitrion == null || idAnfitrion == null || this.anfitrion.getId() != idAnfitrion) {
            emitirErrorJugador(idAnfitrion, "NO_ES_ANFITRION", "Solo el anfitrión puede configurar la partida.");
            return;
        }
        if (maxJugadores < 2 || maxJugadores > 4) {
            emitirErrorJugador(idAnfitrion, "MAX_JUGADORES_INVALIDO",
                    "La cantidad máxima de jugadores debe estar entre 2 y 4.");
            return;
        }
        Dificultad difSeleccionada = catalogoDificultades.obtenerDificultad(nombreDificultad);
        if (difSeleccionada == null) {
            emitirErrorJugador(idAnfitrion, "DIFICULTAD_INVALIDA", "Debes seleccionar una dificultad válida.");
            return;
        }
        if (accionesMap == null || accionesMap.isEmpty()) {
            emitirErrorJugador(idAnfitrion, "ACCIONES_INVALIDAS",
                    "Debes especificar al menos una acción con puntaje.");
            return;
        }

        List<Accion> nuevasAcciones = new ArrayList<>();
        for (Map.Entry<NombreAccion, Integer> entry : accionesMap.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null || entry.getValue() <= 0) {
                emitirErrorJugador(idAnfitrion, "PUNTAJE_INVALIDO",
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
        if (this.anfitrion != null && getJugador(this.anfitrion.getId()) == null) {
            this.anfitrion.activarJugador();
            this.jugadores.add(this.anfitrion);
        }
        this.ultimoError = "";
        this.ultimoCodigoError = null;
        this.idJugadorError = null;
        actualizarDominioDTO();
        this.dominio.setTipoEvento(TipoMensaje.PARTIDA_DISPONIBLE);
        notificarATodos();
    }

    private void emitirErrorJugador(Long idJugador, String codigo, String mensaje) {
        this.ultimoError = mensaje;
        this.ultimoCodigoError = codigo;
        this.idJugadorError = idJugador;
        actualizarDominioDTO();
        this.dominio.setTipoEvento(TipoMensaje.ERROR_JUGADOR);
        notificar();
    }

    /**
     * Agrega un jugador ya preparado directamente a la partida en curso (pruebas de juego).
     */
    synchronized void agregarJugadorEnCursoParaPruebas(JugadorDTO dto) {
        if (dto == null) {
            return;
        }
        long id = dto.getId() != null ? dto.getId() : siguienteIdUnico();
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
        this.dominio.setTipoEvento(TipoMensaje.ESTADO);
        notificarATodos();
    }

    public synchronized void agregarJugador(Jugador j) {
        if (j != null) {
            if (getJugador(j.getId()) == null) {
                jugadores.add(j);
            }
            if (buscarEnRegistrados(j.getId()) == null) {
                jugadoresRegistrados.add(j);
            }
            if (this.anfitrion == null) {
                this.anfitrion = j;
            }
            if (this.estado == EstadoPartida.SIN_CONFIGURAR) {
                this.estado = EstadoPartida.SELECCIONANDO_CARTAS;
            }
            actualizarDominioDTO();
            this.dominio.setTipoEvento(TipoMensaje.JUGADOR_REGISTRADO);
            notificarATodos();
        }
    }

    public synchronized void registrarJugador(JugadorDTO dto) {
        if (dto == null) {
            return;
        }
        long id = dto.getId() != null ? dto.getId() : (long) (jugadores.size() + 1);
        generadorIdJugador.updateAndGet(actual -> Math.max(actual, id + 1));
        Jugador existente = getJugador(id);
        if (existente != null) {
            existente.setActivo(true);
            if (this.anfitrion == null) {
                this.anfitrion = existente;
            }
            actualizarDominioDTO();
            this.dominio.setTipoEvento(TipoMensaje.JUGADOR_REGISTRADO);
            notificarATodos();
            return;
        }
        String nombre = dto.getNombre() != null && !dto.getNombre().isBlank()
                ? dto.getNombre()
                : "Jugador " + id;
        String imagen = dto.getImagen() != null ? dto.getImagen() : "avatar_" + id;
        Jugador nuevo = new Jugador(id, nombre, imagen);
        jugadores.add(nuevo);
        if (buscarEnRegistrados(id) == null) {
            jugadoresRegistrados.add(nuevo);
        }
        if (this.anfitrion == null) {
            this.anfitrion = nuevo;
        }
        if (this.estado == EstadoPartida.SIN_CONFIGURAR) {
            this.estado = EstadoPartida.SELECCIONANDO_CARTAS;
        }
        ultimoError = "";
        ultimoCodigoError = null;
        idJugadorError = null;
        actualizarDominioDTO();
        this.dominio.setTipoEvento(TipoMensaje.JUGADOR_REGISTRADO);
        notificarATodos();
    }

    /**
     * Registra una solicitud de ingreso pendiente para evaluación del anfitrión (CU 2).
     */
    public synchronized void registrarSolicitud(Jugador j) {
        if (j != null) {
            j.setActivo(false);
            solicitudesPendientes.add(j);
        }
    }

    public synchronized void solicitarUnirse(JugadorDTO dto) {
        if (dto == null) {
            return;
        }
        long id = dto.getId() != null ? dto.getId() : siguienteIdUnico();
        generadorIdJugador.updateAndGet(actual -> Math.max(actual, id + 1));
        dto.setId(id);

        Jugador perfilRegistrado = buscarEnRegistrados(id);
        String nombre = (dto.getNombre() != null && !dto.getNombre().isBlank())
                ? dto.getNombre().trim()
                : (perfilRegistrado != null ? perfilRegistrado.getNombre() : "Jugador " + id);
        String imagen = (dto.getImagen() != null && !dto.getImagen().isBlank())
                ? dto.getImagen().trim()
                : (perfilRegistrado != null ? perfilRegistrado.getImagen() : "avatar_" + id);

        Jugador solicitante = new Jugador(id, nombre, imagen, null, false);
        solicitarUnirse(solicitante);
    }

    public synchronized void solicitarUnirse(Jugador j) {
        if (j == null) {
            return;
        }
        boolean disponible = validarPartidaDisponible()
                && getJugador(j.getId()) == null
                && buscarSolicitudPendiente(j.getId()) == null;
        if (disponible) {
            registrarSolicitud(j);
            ultimoError = "";
            ultimoCodigoError = null;
            idJugadorError = null;
        }
        actualizarDominioDTO();
        this.dominio.setTipoEvento(TipoMensaje.SOLICITAR_UNIRSE);
        notificarATodos();
    }

    public synchronized void aprobarIngreso(Long idJugador) {
        Jugador solicitante = buscarSolicitudPendiente(idJugador);
        if (solicitante == null) {
            return;
        }
        if (!validarPartidaDisponible()) {
            eliminarSolicitud(idJugador);
            actualizarDominioDTO();
            this.dominio.setTipoEvento(TipoMensaje.NO_DISPONIBLE);
            notificarATodos();
            return;
        }
        solicitante.activarJugador();
        eliminarSolicitud(idJugador);
        if (getJugador(solicitante.getId()) == null) {
            jugadores.add(solicitante);
        }
        if (buscarEnRegistrados(solicitante.getId()) == null) {
            jugadoresRegistrados.add(solicitante);
        }
        ultimoError = "";
        ultimoCodigoError = null;
        idJugadorError = null;
        actualizarDominioDTO();
        this.dominio.setTipoEvento(TipoMensaje.SALA_ACTUALIZADA);
        notificarATodos();
    }

    public synchronized void rechazarIngreso(Long idJugador) {
        if (buscarSolicitudPendiente(idJugador) == null) {
            return;
        }
        eliminarSolicitud(idJugador);
        actualizarDominioDTO();
        this.dominio.setTipoEvento(TipoMensaje.SOLICITUD_RECHAZADA);
        notificarATodos();
    }

    private static final int MIN_JUGADORES_INICIO = 2;

    public synchronized void iniciarPartida() {
        if (jugadores.size() < MIN_JUGADORES_INICIO) {
            this.ultimoError = "Se requieren al menos " + MIN_JUGADORES_INICIO + " jugadores para iniciar la partida.";
            this.ultimoCodigoError = "MIN_JUGADORES_INSUFICIENTES";
            actualizarDominioDTO();
            return;
        }
        this.iniciada = true;
        if (!this.terminada && this.estado != EstadoPartida.EN_CURSO) {
            this.estado = EstadoPartida.SELECCIONANDO_CARTAS;
        }
        actualizarDominioDTO();
    }

    public synchronized void iniciarSeleccionCartas() {
        if (jugadores.size() < MIN_JUGADORES_INICIO) {
            iniciarPartida();
            return;
        }
        iniciarPartida();
        this.dominio.setTipoEvento(TipoMensaje.INICIAR_PARTIDA);
        notificarATodos();
    }

    public synchronized boolean isIniciada() {
        return iniciada;
    }

    public synchronized void setIniciada(boolean iniciada) {
        this.iniciada = iniciada;
    }

    private void eliminarSolicitud(Long idJugador) {
        if (idJugador != null) {
            solicitudesPendientes.removeIf(j -> j.getId() == idJugador);
        }
    }

    private Jugador buscarSolicitudPendiente(Long idJugador) {
        if (idJugador == null) {
            return null;
        }
        for (Jugador j : solicitudesPendientes) {
            if (j.getId() == idJugador) {
                return j;
            }
        }
        return null;
    }

    private Jugador buscarEnRegistrados(Long idJugador) {
        if (idJugador == null) {
            return null;
        }
        for (Jugador j : jugadoresRegistrados) {
            if (j.getId() == idJugador) {
                return j;
            }
        }
        return null;
    }

    private long siguienteIdUnico() {
        long candidato;
        do {
            candidato = generadorIdJugador.getAndIncrement();
        } while (getJugador(candidato) != null
                || buscarSolicitudPendiente(candidato) != null
                || buscarEnRegistrados(candidato) != null);
        return candidato;
    }

    public synchronized List<Jugador> getJugadores() {
        return jugadores;
    }

    public synchronized List<Jugador> getJugadoresRegistrados() {
        return Collections.unmodifiableList(jugadoresRegistrados);
    }

    public synchronized List<Jugador> getSolicitudesPendientes() {
        return Collections.unmodifiableList(solicitudesPendientes);
    }

    public synchronized Jugador getAnfitrion() {
        return anfitrion;
    }

    public synchronized void setAnfitrion(Jugador anfitrion) {
        this.anfitrion = anfitrion;
        actualizarDominioDTO();
    }

    public synchronized Dificultad getDificultad() {
        return dificultad;
    }

    public synchronized int getMaxJugadores() {
        return maxJugadores;
    }

    public synchronized void setMaxJugadores(int maxJugadores) {
        if (maxJugadores > 0) {
            this.maxJugadores = maxJugadores;
        }
    }

    public synchronized List<Accion> getAcciones() {
        return acciones;
    }

    public synchronized Jugador getGanador() {
        return ganador;
    }

    public synchronized boolean isTerminada() {
        return terminada;
    }

    public synchronized EstadoPartida getEstado() {
        return estado;
    }

    public synchronized DominioDTO obtenerEstadoActual() {
        return dominio;
    }

    public synchronized Tarjeta getUltimaTarjeta() {
        return tirado.getUltimaTarjeta();
    }

    public void suscribir(IObserverDominio s) {
        if (s != null && !suscriptores.contains(s)) {
            suscriptores.add(s);
        }
    }

    public synchronized Tarjeta sacarTarjeta() {
        if (estado == EstadoPartida.SIN_CONFIGURAR
                || estado == EstadoPartida.TERMINADA
                || estado == EstadoPartida.FINALIZADA) {
            return null;
        }
        if (mazo.estaVacio()) {
            terminarPartida();
            return null;
        }
        this.iniciada = true;
        Tarjeta t = mazo.getTarjetaRandom();
        mazo.removeTarjeta(t);
        tirado.addTarjetaMazo(t);
        ultimoError = "";
        ultimoCodigoError = null;
        idJugadorError = null;
        actualizarDominioDTO();
        this.dominio.setTipoEvento(TipoMensaje.TARJETA_TIRADA);
        notificarATodos();
        return t;
    }

    private void notificar() {
        for (IObserverDominio s : suscriptores) {
            s.alCambiarEstado(dominio);
        }
    }

    private void notificarATodos() {
        dominio.setJugadorNotificado(null);
        notificar();
    }

    private void notificarA(Jugador j) {
        if (j == null) {
            notificarATodos();
            return;
        }
        dominio.setJugadorNotificado(MapperDominio.aJugadorDTO(j));
        notificar();
    }

    public synchronized Jugador getJugador(Long id) {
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

    public synchronized void reclamarAccion(NombreAccion accion, Long idJugador) {
        Accion accionReclamada = null;
        for (Accion a : acciones) {
            if (a.getNombre() == accion) {
                accionReclamada = a;
                break;
            }
        }
        Jugador j = getJugador(idJugador);
        boolean exito = false;

        if (accionReclamada != null && !accionReclamada.isRealized()) {
            if (j != null && j.reclamarAccion(accionReclamada)) {
                ultimoError = j.getNombre() + " reclamó " + accionReclamada.getNombre().getEtiqueta()
                        + " (+" + accionReclamada.getPuntaje() + " pts)";
                ultimoCodigoError = null;
                idJugadorError = null;
                exito = true;
                if (accionReclamada.getNombre() == NombreAccion.LLENA) {
                    ganador = j;
                    j.setGanador();
                    marcarTerminada();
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

        if (exito) {
            if (terminada) {
                this.dominio.setTipoEvento(TipoMensaje.PARTIDA_TERMINADA);
            } else {
                this.dominio.setTipoEvento(TipoMensaje.ACCION_RECLAMADA);
            }
            this.dominio.setJugadorNotificado(MapperDominio.aJugadorDTO(j));
            notificar();
        } else {
            this.dominio.setTipoEvento(TipoMensaje.ERROR);
            notificarA(j);
        }
    }

    public synchronized void marcarCasilla(Long idCasilla, Long idJugador) {
        Tarjeta t = tirado.getUltimaTarjeta();
        Jugador j = getJugador(idJugador);
        boolean exito = false;

        if (j != null && t != null && idCasilla != null) {
            exito = j.marcarCasilla(idCasilla, t);
            if (exito) {
                ultimoError = "";
                ultimoCodigoError = null;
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

        if (exito) {
            this.dominio.setTipoEvento(TipoMensaje.CASILLA_MARCADA);
            this.dominio.setJugadorNotificado(MapperDominio.aJugadorDTO(j));
            notificar();
        } else {
            this.dominio.setTipoEvento(TipoMensaje.ERROR);
            notificarA(j);
        }
    }

    public synchronized void terminarPartida() {
        marcarTerminada();
        actualizarDominioDTO();
        this.dominio.setTipoEvento(TipoMensaje.PARTIDA_TERMINADA);
        notificarATodos();
    }

    private void marcarTerminada() {
        this.terminada = true;
        this.estado = EstadoPartida.TERMINADA;
    }

    private void actualizarDominioDTO() {
        this.dominio = MapperDominio.aDominioDTO(this, tirado.getUltimaTarjeta(), ultimoError, terminada);
        List<JugadorDTO> js = new ArrayList<>();
        for (Jugador j : jugadores) {
            js.add(MapperDominio.aJugadorDTO(j));
        }
        this.dominio.setJugadores(js);
        if (this.dominio != null) {
            this.dominio.setIdJugadorError(idJugadorError);
            this.dominio.setCodigoError(ultimoCodigoError);
        }
    }

    public synchronized void seleccionarCarta(Long idCarta, Long idJugador) {
        Jugador j = getJugador(idJugador);
        if (j == null) {
            ultimoError = "Fallo para poder reconocer al jugador.";
            idJugadorError = idJugador;
            actualizarDominioDTO();
            this.dominio.setTipoEvento(TipoMensaje.ERROR);
            notificarATodos();
            return;
        }
        Carta c = cartas.getCarta(idCarta);
        if (c == null) {
            ultimoError = "No se pudo seleccionar la carta.";
            idJugadorError = idJugador;
            actualizarDominioDTO();
            this.dominio.setTipoEvento(TipoMensaje.ERROR);
            notificarA(j);
            return;
        }
        j.seleccionarCarta(c);
        ultimoError = "";
        ultimoCodigoError = null;
        idJugadorError = null;

        boolean todasListas = true;
        for (Jugador jugador : jugadores) {
            if (!jugador.isCartaSeleccionada()) {
                todasListas = false;
                break;
            }
        }
        if (todasListas) {
            this.iniciada = true;
            estado = EstadoPartida.EN_CURSO;
            mazo.barajar();
        } else {
            estado = EstadoPartida.SELECCIONANDO_CARTAS;
        }
        actualizarDominioDTO();
        if (todasListas) {
            this.dominio.setTipoEvento(TipoMensaje.PARTIDA_ARRANCADA);
            notificarATodos();
        } else {
            this.dominio.setTipoEvento(TipoMensaje.CARTA_ASIGNADA);
            notificarA(j);
        }
    }

    public synchronized void getCatalogo(Long idJugador) {
        Jugador j = getJugador(idJugador);
        if (j == null) {
            ultimoError = "Este jugador no está en la partida!";
            idJugadorError = idJugador;
            actualizarDominioDTO();
            this.dominio.setTipoEvento(TipoMensaje.ERROR);
            notificarA(j);
            return;
        }
        List<CartaDTO> catalogo = new ArrayList<>();
        for (Carta c : cartas.getCartas()) {
            catalogo.add(MapperDominio.aCartaDTO(c));
        }
        actualizarDominioDTO();
        this.dominio.setTipoEvento(TipoMensaje.CATALOGO_DEVUELTO);
        CatalogoCartasDTO dto = new CatalogoCartasDTO();
        dto.setCartas(catalogo);
        this.dominio.setCatalogo(dto);
        notificarA(j);
    }
}
