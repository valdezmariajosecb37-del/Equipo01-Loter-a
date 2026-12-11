package com.mycompany.loteria_interceptorared;

import dtos.IMensajeRed;
import dtos.JugadorDTO;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import receptor.IReceptorExterno;
import serializadora.IDeserializadoraParcial;

/**
 * Interceptor de mensajes entrantes desde la red que enruta cada paquete hacia
 * el {@link IFuenteEntregable} correspondiente por {@code idJugador} o {@code idCliente},
 * o delega la vinculación inicial de un cliente nuevo.
 *
 * @author maria
 */
public class Receptora implements IReceptorExterno {

    private final List<IFuenteEntregable> clientes;
    private final IDeserializadoraParcial deserializadora;
    private IFuenteIngreso gestorIngreso;

    public Receptora(IDeserializadoraParcial deserializadora) {
        this(deserializadora, null);
    }

    public Receptora(IDeserializadoraParcial deserializadora, IFuenteIngreso gestorIngreso) {
        this.deserializadora = deserializadora;
        this.gestorIngreso = gestorIngreso;
        this.clientes = new CopyOnWriteArrayList<>();
    }

    public void setGestorIngreso(IFuenteIngreso gestorIngreso) {
        this.gestorIngreso = gestorIngreso;
    }

    @Override
    public void update(byte[] mensaje) {
        IMensajeRed cabecera = deserializadora.extraerMensajeParcial(mensaje);
        String idCliente = cabecera != null ? cabecera.getIdCliente() : null;

        JugadorDTO j = deserializadora.extraerJugadorOpcional(mensaje);
        if (j != null && j.getId() != null) {
            for (IFuenteEntregable f : clientes) {
                if (j.getId().equals(f.getIdJugador())) {
                    f.notificarLlegada(mensaje);
                    return;
                }
            }
        }

        if (idCliente != null && !idCliente.isBlank()) {
            for (IFuenteEntregable f : clientes) {
                if (idCliente.equals(f.getIdCliente())) {
                    f.notificarLlegada(mensaje);
                    return;
                }
            }
        }

        if (gestorIngreso != null) {
            gestorIngreso.notificarIngreso(mensaje);
        }
    }

    public void agregarFuente(IFuenteEntregable f) {
        if (f == null) {
            return;
        }
        for (IFuenteEntregable existente : clientes) {
            if (existente == f) {
                return;
            }
            if (f.getIdJugador() != null && f.getIdJugador().equals(existente.getIdJugador())) {
                return;
            }
            if (f.getIdCliente() != null && f.getIdCliente().equals(existente.getIdCliente())) {
                return;
            }
        }
        clientes.add(f);
    }
}
