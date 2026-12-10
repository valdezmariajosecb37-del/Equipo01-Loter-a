package serializadora;

/**
 * Fábrica simple que oculta la implementación concreta de {@link ISerializadora}.
 *
 * @author maria
 */
public class SerializadoraFactory {

    /**
     * Crea una instancia de {@link ISerializadora} (método definido en el diagrama de diseño).
     */
    public static ISerializadora crear() {
        return new Serializadora();
    }

    /**
     * Alias compatible para obtener la serializadora.
     */
    public static ISerializadora crearSerializadora() {
        return crear();
    }

    /**
     * Crea una instancia de deserializadora parcial para enrutamiento de paquetes.
     */
    public static IDeserializadoraParcial crearDeserializadoraParcial() {
        return new Serializadora();
    }
}
