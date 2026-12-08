package pe.com.donpepe.minimarket.model;

public enum RolUsuario {
    ADMINISTRADOR("Administrador"),
    CAJERO("Cajero"),
    ALMACENERO("Almacenero");

    private final String etiqueta;
    RolUsuario(String etiqueta) { this.etiqueta = etiqueta; }
    public String getEtiqueta() { return etiqueta; }
}
