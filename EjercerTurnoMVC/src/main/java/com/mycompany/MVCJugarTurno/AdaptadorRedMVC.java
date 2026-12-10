package com.mycompany.MVCJugarTurno;

import com.mycompany.loteria_comun.enums.NombreAccion;
import dispatcher.IDispatcher;
import dtos.CasillaDTO;
import dtos.DominioDTO;
import dtos.EstadoActualizadoDTO;
import dtos.IMensajeRed;
import dtos.JugadorDTO;
import dtos.JugadorRegistradoDTO;
import dtos.MarcarCasillaDTO;
import dtos.ReclamarAccionDTO;
import dtos.RegistrarJugadorDTO;
import receptor.IReceptorExterno;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

/**
 * Frontera de red del subsistema MVC Jugar Turno como Fuente de Conocimiento del Blackboard.
 *
 * @author nafbr
 */
public class AdaptadorRedMVC implements IReceptorExterno, IEnviadorAccionesMVC {

    private final ModeloTablero modelo;
    private final IDispatcher dispatcher;
    private final ISerializadora serializadora;
    private final JugadorDTO jugadorLocal;
    private final String hostServidor;
    private final int puertoServidor;
    private Runnable accionDesconectar;

    public AdaptadorRedMVC(
            ModeloTablero modelo,
            IDispatcher dispatcher,
            JugadorDTO jugadorLocal,
            String hostServidor,
            int puertoServidor) {
        this(modelo, dispatcher, SerializadoraFactory.crearSerializadora(), jugadorLocal, hostServidor, puertoServidor);
    }

    public AdaptadorRedMVC(
            ModeloTablero modelo,
            IDispatcher dispatcher,
            ISerializadora serializadora,
            JugadorDTO jugadorLocal,
            String hostServidor,
            int puertoServidor) {
        this.modelo = modelo;
        if (this.modelo != null && jugadorLocal != null && jugadorLocal.getId() != null) {
            this.modelo.setIdJugadorLocal(jugadorLocal.getId());
        }
        this.dispatcher = dispatcher;
        this.serializadora = serializadora != null ? serializadora : SerializadoraFactory.crearSerializadora();
        this.jugadorLocal = jugadorLocal;
        this.hostServidor = hostServidor;
        this.puertoServidor = puertoServidor;
    }

    public void setAccionDesconectar(Runnable accionDesconectar) {
        this.accionDesconectar = accionDesconectar;
    }

    @Override
    public void enviarMarcarCasilla(dominio.Casilla casilla) {
        if (casilla == null) {
            return;
        }
        CasillaDTO dto = new CasillaDTO();
        dto.setId(casilla.getNumero() != null ? casilla.getNumero().longValue() : null);
        dto.setNumero(casilla.getNumero());
        dto.setFila(casilla.getFila());
        dto.setColumna(casilla.getColumna());

        enviarEvento(new MarcarCasillaDTO(dto, jugadorLocal));
    }

    @Override
    public void enviarReclamarAccion(String nombreAccion) {
        if (nombreAccion == null) {
            return;
        }
        NombreAccion accionEnum = mapearAccion(nombreAccion);
        if (accionEnum == null) {
            return;
        }

        enviarEvento(new ReclamarAccionDTO(accionEnum, jugadorLocal));
    }

    @Override
    public void registrarJugador(String ipRetorno, int puertoRetorno) {
        enviarEvento(new RegistrarJugadorDTO(jugadorLocal, ipRetorno, puertoRetorno));
    }

    @Override
    public void desconectar() {
        if (accionDesconectar != null) {
            accionDesconectar.run();
        }
    }

    @Override
    public void update(byte[] mensaje) {
        IMensajeRed evento = serializadora.deserializar(mensaje);
        switch (evento) {
            case EstadoActualizadoDTO estado -> procesarEstado(estado.getDominio());
            case JugadorRegistradoDTO registrado -> {
                if (modelo != null && registrado.getIdJugador() != null) {
                    modelo.setIdJugadorLocal(registrado.getIdJugador());
                }
            }
            case null, default -> {
            }
        }
    }

    private void enviarEvento(IMensajeRed evento) {
        if (dispatcher == null || evento == null) {
            return;
        }
        dispatcher.enviar(serializadora.serializar(evento));
    }

    private void procesarEstado(DominioDTO dominio) {
        if (modelo == null || dominio == null) {
            return;
        }
        javax.swing.SwingUtilities.invokeLater(() -> modelo.sincronizarDesdeBlackboard(dominio));
    }

    private NombreAccion mapearAccion(String nombre) {
        return switch (nombre.toUpperCase().trim()) {
            case "LLENA" -> NombreAccion.LLENA;
            case "CENTRO" -> NombreAccion.CENTRO;
            case "CHORRO", "LINEA", "LÍNEA" -> NombreAccion.LINEA;
            case "CUATRO ESQUINAS", "CUATRO_ESQUINAS" -> NombreAccion.CUATRO_ESQUINAS;
            default -> null;
        };
    }

}
