package GSILabs.BModel;

import GSILabs.serializable.XMLRepresentable;

/**
 * Representa un Restaurante que hereda de Local y es Reservable.
 * @author Joel Vilchez, Urko Inés, Aimar Ijurko, Iker Fernandez, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class Restaurante extends Local implements Reservable, XMLRepresentable {

    private static final long serialVersionUID = 1L;
    /** Precio medio estimado por comensal. */
    private float precioEstimado;
    /** Aforo máximo total de comensales del restaurante. */
    private int capacidadMaximaTotal;
    /** Capacidad máxima permitida por mesa. */
    private int capacidadMaximaMesa;
    
    /**
     * Constructor de Restaurante.
     * @param nombre el nombre del local
     * @param direccion la dirección del local
     * @param descripcion la descripción del local
     * @param precioEstimado el precio estimado del restaurante
     * @param capacidadMaximaTotal la capacidad máxima total de personas
     * @param capacidadMaximaMesa la capacidad máxima por mesa
     * @throws IllegalArgumentException si el precio estimado es negativo, si las capacidades son menores o iguales a 0, 
     *                                  si la capacidad por mesa supera a la total, o si el nombre es nulo o vacío, 
     *                                  la dirección es nula, o la descripción supera los 300 caracteres.
     */
    public Restaurante(String nombre, Direccion direccion, String descripcion, 
            float precioEstimado, int capacidadMaximaTotal, int capacidadMaximaMesa) {
        super(nombre, direccion, descripcion);
        
        if (precioEstimado < 0) {
            throw new IllegalArgumentException("El precio estimado no puede ser negativo.");
        }
        if (capacidadMaximaTotal <= 0 || capacidadMaximaMesa <= 0) {
            throw new IllegalArgumentException("Las capacidades máximas deben ser mayores que cero.");
        }
        if (capacidadMaximaMesa > capacidadMaximaTotal) {
            throw new IllegalArgumentException("La capacidad máxima por mesa no puede superar la capacidad máxima total.");
        }
        
        this.precioEstimado = precioEstimado;
        this.capacidadMaximaTotal = capacidadMaximaTotal;
        this.capacidadMaximaMesa = capacidadMaximaMesa;
    }

    /**
     * Obtiene el precio estimado del restaurante.
     * @return el precio estimado
     */
    public float getPrecioEstimado() {
        return precioEstimado;
    }

    /**
     * Establece el precio estimado del restaurante.
     * @param precioEstimado el nuevo precio estimado
     * @throws IllegalArgumentException si el precio estimado es negativo
     */
    public void setPrecioEstimado(float precioEstimado) {
        if (precioEstimado < 0) {
            throw new IllegalArgumentException("El precio estimado no puede ser negativo.");
        }
        this.precioEstimado = precioEstimado;
    }

    /**
     * Obtiene la capacidad máxima total del restaurante.
     * @return la capacidad máxima total
     */
    public int getCapacidadMaximaTotal() {
        return capacidadMaximaTotal;
    }

    /**
     * Establece la capacidad máxima total del restaurante.
     * @param capacidadMaximaTotal la nueva capacidad máxima total
     * @throws IllegalArgumentException si la capacidad es menor o igual a 0, o menor que la capacidad por mesa actual
     */
    public void setCapacidadMaximaTotal(int capacidadMaximaTotal) {
        if (capacidadMaximaTotal <= 0) {
            throw new IllegalArgumentException("La capacidad máxima total debe ser mayor que cero.");
        }
        if (capacidadMaximaTotal < this.capacidadMaximaMesa) {
            throw new IllegalArgumentException("La capacidad máxima total no puede ser menor que la capacidad máxima por mesa actual.");
        }
        this.capacidadMaximaTotal = capacidadMaximaTotal;
    }

    /**
     * Obtiene la capacidad máxima por mesa del restaurante.
     * @return la capacidad máxima por mesa
     */
    public int getCapacidadMaximaMesa() {
        return capacidadMaximaMesa;
    }

    /**
     * Establece la capacidad máxima por mesa del restaurante.
     * @param capacidadMaximaMesa la nueva capacidad máxima por mesa
     * @throws IllegalArgumentException si la capacidad es menor o igual a 0, o mayor que la capacidad total actual
     */
    public void setCapacidadMaximaMesa(int capacidadMaximaMesa) {
        if (capacidadMaximaMesa <= 0) {
            throw new IllegalArgumentException("La capacidad máxima por mesa debe ser mayor que cero.");
        }
        if (capacidadMaximaMesa > this.capacidadMaximaTotal) {
            throw new IllegalArgumentException("La capacidad máxima por mesa no puede superar la capacidad máxima total actual.");
        }
        this.capacidadMaximaMesa = capacidadMaximaMesa;
    }

    /**
     * Calcula el código hash del restaurante a partir de los atributos que usa
     * {@link #equals(Object)} (nombre y dirección, heredados de Local).
     *
     * @return El código hash del objeto.
     */
    @Override
    public int hashCode() {
        return super.hashCode();
    }

    /**
     * Compara este restaurante con otro objeto. Dos restaurantes son iguales si
     * son de la misma clase y coinciden en nombre y dirección; el precio y las
     * capacidades no intervienen en la comparación.
     *
     * @param obj Objeto con el que comparar.
     * @return true si ambos objetos son iguales; false en caso contrario.
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        return super.equals(obj);
    }

    /**
     * Devuelve una representación textual del restaurante: los datos de Local
     * más el precio estimado y las capacidades máximas.
     *
     * @return Cadena descriptiva del restaurante.
     */
    @Override
    public String toString() {
        return "Restaurante{" + super.toString() + ", precioEstimado=" + precioEstimado + ", capacidadMaximaTotal=" + capacidadMaximaTotal + ", capacidadMaximaMesa=" + capacidadMaximaMesa + '}';
    }

    /**
     * Genera la representación en formato XML del restaurante, incluyendo precio y capacidades.
     * @return Cadena de texto con la estructura XML del objeto.
     */
    @Override
    public String toXML() {
        StringBuilder sb = new StringBuilder();
        sb.append("<restaurante>\n");
        sb.append("    <nombre>").append(escapeXML(getNombre())).append("</nombre>\n");
        if (getDireccion() != null) {
            String dirXml = getDireccion().toXML().replace("\n", "\n    ");
            sb.append("    ").append(dirXml).append("\n");
        }
        sb.append("    <descripcion>").append(escapeXML(getDescripcion())).append("</descripcion>\n");
        sb.append("    <precioEstimado>").append(precioEstimado).append("</precioEstimado>\n");
        sb.append("    <capacidadMaximaTotal>").append(capacidadMaximaTotal).append("</capacidadMaximaTotal>\n");
        sb.append("    <capacidadMaximaMesa>").append(capacidadMaximaMesa).append("</capacidadMaximaMesa>\n");
        sb.append("</restaurante>");
        return sb.toString();
    }
}