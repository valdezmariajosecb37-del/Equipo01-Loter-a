package com.mycompany.loteria_fuentes;

import com.mycompany.loteria_dominio.IDominio;
import com.mycompany.loteria_interceptorared.IFuenteEntregable;
import dispatcher.IDispatcher;
import dtos.AvataresDisponiblesDTO;
import dtos.ConfigurarPartidaDTO;
import dtos.ErrorJugadorDTO;
import dtos.IMensajeRed;
import dtos.JugadorRegistradoDTO;
import dtos.MarcarCasillaDTO;
import dtos.ObtenerAvataresDTO;
import dtos.ReclamarAccionDTO;
import dtos.RegistrarJugadorDTO;
import java.util.List;
import receptor.IReceptorExterno;
import serializadora.ISerializadora;

/**
 * Fuente de conocimiento representante de un cliente remoto conectado al servidor Blackboard.
 * Procesa comandos ligeros {@link IMensajeRed} sobre {@link IDominio} y reenvía salidas puntuales
 * o globales mediante {@link IDispatcher}.
 *
 * @author maria
 */
public class ClienteRemoto extends FuenteConocimiento
        implements IFuenteNotificable, IFuenteEntregable, IReceptorExterno {

    private Long idJugador;
    private String idCliente;
    private final ISerializadora serializador;
    private IDispatcher dispatcher;
    private IMensajeRed eventoActual;

    public ClienteRemoto(Long idJugador, String idCliente, ISerializadora serializador, IDominio dominio) {
        super(dominio);
        this.idJugador = idJugador;
        this.idCliente = idCliente;
        this.serializador = serializador;
    }

    public ClienteRemoto(dtos.JugadorDTO jugador, ISerializadora serializador, IDominio dominio) {
        this(jugador != null ? jugador.getId() : null,
                jugador != null && jugador.getId() != null ? "jugador-" + jugador.getId() : null,
                serializador,
                dominio);
    }

    public void setDispatcher(IDispatcher d) {
        this.dispatcher = d;
    }

    public void setIdCliente(String idCliente) {
        this.idCliente = idCliente;
    }

    public void iniciar() {
        // Fuente reactiva a eventos de red; no requiere hilos adicionales propios.
    }

    @Override
    public void ejecutar() {
        switch (eventoActual) {
            case ObtenerAvataresDTO ignored -> atenderObtenerAvatares();
            case RegistrarJugadorDTO reg -> atenderRegistrarJugador(reg);
            case ConfigurarPartidaDTO cfg -> atenderConfigurarPartida(cfg);
            case MarcarCasillaDTO marcar -> {
                Long idObj = marcar.getJugador() != null && marcar.getJugador().getId() != null
                        ? marcar.getJugador().getId()
                        : this.idJugador;
                dominio.marcarCasilla(marcar.getCasilla(), idObj);
            }
            case ReclamarAccionDTO reclamar -> {
                Long idObj = reclamar.getJugador() != null && reclamar.getJugador().getId() != null
                        ? reclamar.getJugador().getId()
                        : this.idJugador;
                dominio.reclamarAccion(reclamar.getAccion(), idObj);
            }
            case null, default -> {
            }
        }
    }

    private void atenderObtenerAvatares() {
        List<String> avatares = dominio.obtenerAvatares();
        enviarDirecto(new AvataresDisponiblesDTO(idCliente, avatares));
    }

    private void atenderRegistrarJugador(RegistrarJugadorDTO reg) {
        JugadorRegistradoDTO registrado = dominio.registrarJugador(reg.getNombre(), reg.getImagen());
        if (registrado == null || registrado.getIdJugador() == null) {
            enviarDirecto(new ErrorJugadorDTO(
                    idCliente, idCliente, null,
                    "NOMBRE_INVALIDO",
                    "El nombre del jugador es obligatorio."
            ));
            return;
        }
        this.idJugador = registrado.getIdJugador();
        registrado.setIdClienteDestino(idCliente);
        enviarDirecto(registrado);
    }

    private void atenderConfigurarPartida(ConfigurarPartidaDTO cfg) {
        Long idAnf = cfg.getIdAnfitrion() != null ? cfg.getIdAnfitrion() : this.idJugador;
        dominio.configurarPartida(idAnf, cfg.getDificultad(), cfg.getMaxJugadores(), cfg.getAcciones());
    }

    private void enviarDirecto(IMensajeRed mensaje) {
        if (dispatcher == null || mensaje == null) {
            return;
        }
        dispatcher.enviar(serializador.serializar(mensaje));
    }

    @Override
    public void notificarCambio(IMensajeRed evento) {
        if (dispatcher == null || evento == null) {
            return;
        }
        if (evento instanceof ErrorJugadorDTO error
                && error.getIdJugador() != null
                && !error.getIdJugador().equals(this.idJugador)) {
            return;
        }
        enviarDirecto(evento);
    }

    @Override
    public void update(byte[] mensaje) {
        notificarLlegada(mensaje);
    }

    @Override
    public synchronized void notificarLlegada(byte[] mensaje) {
        this.eventoActual = serializador.deserializar(mensaje);
        if (this.idCliente == null && this.eventoActual != null && this.eventoActual.getIdCliente() != null) {
            this.idCliente = this.eventoActual.getIdCliente();
        }
        ejecutar();
    }

    @Override
    public Long getIdJugador() {
        return idJugador;
    }

    @Override
    public String getIdCliente() {
        return idCliente;
    }
}
