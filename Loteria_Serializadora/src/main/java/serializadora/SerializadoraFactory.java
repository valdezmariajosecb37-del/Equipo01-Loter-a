package serializadora;

/**
 * Fábrica pública para obtener instancias de {@link ISerializadora} e {@link IDeserializadoraParcial}.
 */
public final class SerializadoraFactory {

    private SerializadoraFactory() {
    }

    public static ISerializadora crear() {
        return new Serializadora();
    }

    public static ISerializadora crearSerializadora() {
        return crear();
    }

    public static IDeserializadoraParcial crearDeserializadoraParcial() {
        return new Serializadora();
    }
}
