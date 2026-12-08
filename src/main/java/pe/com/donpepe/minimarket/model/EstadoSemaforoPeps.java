package pe.com.donpepe.minimarket.model;

public enum EstadoSemaforoPeps {
    VENCIDO("Vencido"),
    ROJO("Critico (<15d)"),
    AMARILLO("Por vencer (15-30d)"),
    VERDE("Normal (>30d)");

    private final String etiqueta;
    EstadoSemaforoPeps(String etiqueta) { this.etiqueta = etiqueta; }
    public String getEtiqueta() { return etiqueta; }
}
