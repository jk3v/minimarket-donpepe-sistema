package pe.com.donpepe.minimarket.service;
import pe.com.donpepe.minimarket.model.*;
public interface PoliticaDescuentoStrategy {
    double calcularDescuentoUnitario(Producto producto, LoteProducto loteAsignado);
}
