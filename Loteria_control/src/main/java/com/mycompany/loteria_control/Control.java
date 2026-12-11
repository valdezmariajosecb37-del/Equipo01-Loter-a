package com.mycompany.loteria_control;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_dominio.IObserverDominio;
import com.mycompany.loteria_fuentes.FuenteConocimiento;
import com.mycompany.loteria_fuentes.Griton;
import com.mycompany.loteria_fuentes.IFuenteNotificable;
import dtos.DominioDTO;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Controlador reactivo del Blackboard: observa el dominio, activa el gritón cuando
 * la partida pasa a {@link EstadoPartida#EN_CURSO} y difunde cambios hacia {@link IFuenteNotificable}.
 *
 * @author Dayanara Peralta G
 */
public class Control implements IObserverDominio {

    private final List<FuenteConocimiento> fuentesConocimiento;
    private final List<IFuenteNotificable> notificables;
    private DominioDTO dominioActual;
    private EstadoPartida estadoAnterior;

    public Control() {
        this.fuentesConocimiento = new CopyOnWriteArrayList<>();
        this.notificables = new CopyOnWriteArrayList<>();
    }

    public Control(List<FuenteConocimiento> fuentesConocimiento, List<IFuenteNotificable> notificables) {
        this.fuentesConocimiento = asegurarListaSegura(fuentesConocimiento);
        this.notificables = asegurarListaSegura(notificables);
    }

    private static <T> List<T> asegurarListaSegura(List<T> lista) {
        if (lista == null) {
            return new CopyOnWriteArrayList<>();
        }
        return (lista instanceof CopyOnWriteArrayList<T>) ? lista : new CopyOnWriteArrayList<>(lista);
    }

    @Override
    public void alCambiarEstado(DominioDTO dominio) {
        if (dominio == null) {
            return;
        }
        EstadoPartida estado = dominio.getEstado();
        this.dominioActual = dominio;

        if (estado == EstadoPartida.EN_CURSO && estadoAnterior != EstadoPartida.EN_CURSO) {
            for (FuenteConocimiento f : fuentesConocimiento) {
                if (f instanceof Griton griton) {
                    griton.iniciar();
                }
            }
        }
        for (IFuenteNotificable notificable : notificables) {
            notificable.notificarCambio(dominio);
        }
        if (evaluarBlackboard()) {
            for (FuenteConocimiento fuente : fuentesConocimiento) {
                fuente.detener();
            }
        }
        estadoAnterior = estado;
    }

    public void suscribirFuente(FuenteConocimiento f) {
        if (f != null && !fuentesConocimiento.contains(f)) {
            fuentesConocimiento.add(f);
        }
    }

    public void suscribirNotificable(IFuenteNotificable n) {
        if (n != null && !notificables.contains(n)) {
            notificables.add(n);
        }
    }

    private boolean evaluarBlackboard() {
        if (dominioActual == null) {
            return false;
        }
        return dominioActual.isPartidaTerminada()
                || dominioActual.getEstado() == EstadoPartida.TERMINADA
                || dominioActual.getEstado() == EstadoPartida.FINALIZADA;
    }
}
