package com.mycompany.loteria_dominio;

import com.mycompany.loteria_comun.enums.NombreDificultad;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Catálogo de dificultades predefinidas en el Blackboard; {@link Partida}
 * selecciona una dificultad según {@link NombreDificultad} sin crear nuevas.
 */
class CatalogoDificultades {

    private final Map<NombreDificultad, Dificultad> dificultades = new EnumMap<>(NombreDificultad.class);

    public CatalogoDificultades() {
        for (NombreDificultad nivel : NombreDificultad.values()) {
            dificultades.put(nivel, new Dificultad(nivel, nivel.getVelocidadSegundos()));
        }
    }

    /**
     * Obtiene la entidad {@link Dificultad} predefinida correspondiente al nivel indicado.
     */
    public Dificultad obtenerDificultad(NombreDificultad nombre) {
        return nombre != null ? dificultades.get(nombre) : null;
    }

    /**
     * Devuelve todas las dificultades predefinidas disponibles en el catálogo.
     */
    public List<Dificultad> obtenerTodas() {
        return List.copyOf(dificultades.values());
    }
}
