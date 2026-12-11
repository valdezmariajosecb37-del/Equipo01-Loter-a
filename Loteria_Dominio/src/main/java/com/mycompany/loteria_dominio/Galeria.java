package com.mycompany.loteria_dominio;

import java.util.List;

/**
 * Catálogo de avatares dentro del Blackboard (servidor) que provee los enlaces
 * web de las imágenes de perfil disponibles para los jugadores.
 */
class Galeria {

    private static final List<String> AVATARES_RED = List.of(
            "https://api.dicebear.com/9.x/adventurer/png?seed=ElGallo&size=128",
            "https://api.dicebear.com/9.x/adventurer/png?seed=LaSirena&size=128",
            "https://api.dxicebear.com/9.x/adventurer/png?seed=ElCatrin&size=128",
            "https://api.dicebear.com/9.x/adventurer/png?seed=LaDama&size=128",
            "https://api.dicebear.com/9.x/adventurer/png?seed=ElDiablito&size=128",
            "https://api.dicebear.com/9.x/adventurer/png?seed=ElCorazon&size=128"
    );

    private final List<String> avatares;

    public Galeria() {
        this.avatares = AVATARES_RED;
    }

    /**
     * Devuelve la lista inmutable de URLs de avatares disponibles en red.
     */
    public List<String> obtenerAvatares() {
        return avatares;
    }

    /**
     * Devuelve la URL predeterminada cuando el cliente no selecciona imagen.
     */
    public String avatarPorDefecto() {
        return avatares.get(0);
    }
}
