package com.mycompany.mvc_salaespera;

import com.mycompany.mvc_salaespera.control.ControlSalaEspera;
import com.mycompany.mvc_salaespera.interfaces.IControlModeloSala;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlSalaEsperaTest {

    @Test
    void aprobarSolicitudDelegaExactamenteAlModelo() {
        ControlModeloSalaDouble modeloDouble = new ControlModeloSalaDouble();
        ControlSalaEspera control = new ControlSalaEspera(modeloDouble);

        control.aprobarSolicitud(42L);
        control.aprobarSolicitud(77L);

        assertEquals(List.of(42L, 77L), modeloDouble.aprobadas);
        assertTrue(modeloDouble.rechazadas.isEmpty());
    }

    @Test
    void rechazarSolicitudDelegaExactamenteAlModelo() {
        ControlModeloSalaDouble modeloDouble = new ControlModeloSalaDouble();
        ControlSalaEspera control = new ControlSalaEspera(modeloDouble);

        control.rechazarSolicitud(99L);

        assertEquals(List.of(99L), modeloDouble.rechazadas);
        assertTrue(modeloDouble.aprobadas.isEmpty());
    }

    @Test
    void constructorRechazaModeloNulo() {
        assertThrows(NullPointerException.class, () -> new ControlSalaEspera(null));
    }

    private static final class ControlModeloSalaDouble implements IControlModeloSala {

        private final List<Long> aprobadas = new ArrayList<>();
        private final List<Long> rechazadas = new ArrayList<>();

        @Override
        public void aprobarSolicitud(Long idJugador) {
            aprobadas.add(idJugador);
        }

        @Override
        public void rechazarSolicitud(Long idJugador) {
            rechazadas.add(idJugador);
        }
    }
}
