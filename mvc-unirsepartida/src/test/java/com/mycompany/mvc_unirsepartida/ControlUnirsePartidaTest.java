package com.mycompany.mvc_unirsepartida;

import com.mycompany.mvc_unirsepartida.control.ControlUnirsePartida;
import com.mycompany.mvc_unirsepartida.interfaces.IControlModeloUnirse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas unitarias headless de {@link ControlUnirsePartida}.
 */
class ControlUnirsePartidaTest {

    private static final class ModeloUnirseDobles implements IControlModeloUnirse {
        int llamadas = 0;
        String ultimoNombre;
        String ultimaImagen;

        @Override
        public void solicitarUnirse(String nombre, String imagen) {
            llamadas++;
            ultimoNombre = nombre;
            ultimaImagen = imagen;
        }
    }

    @Test
    void solicitarUnirseDelegaExactamenteAlModelo() {
        ModeloUnirseDobles doble = new ModeloUnirseDobles();
        ControlUnirsePartida control = new ControlUnirsePartida(doble);

        control.solicitarUnirse("Valentina", "avatar_dama");

        assertEquals(1, doble.llamadas);
        assertEquals("Valentina", doble.ultimoNombre);
        assertEquals("avatar_dama", doble.ultimaImagen);
    }

    @Test
    void constructorRechazaModeloNulo() {
        assertThrows(NullPointerException.class, () -> new ControlUnirsePartida(null));
    }
}
