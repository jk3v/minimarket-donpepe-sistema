package pe.com.donpepe.minimarket.model;

import java.time.LocalDateTime;

public class TurnoCaja {
    private int id;
    private String cajeroUsername;
    private LocalDateTime fechaApertura;
    private LocalDateTime fechaCierre;
    private double fondoInicial;
    private double totalEfectivoVentas;
    private double totalYapePlin;
    private double totalTarjeta;
    private double totalCreditoFiado;
    private double totalAmortizacionesEfectivo;
    private double efectivoContadoReal;
    private double diferenciaArqueo;
    private String justificacionDescuadre;
    private boolean abierto;

    public TurnoCaja(int id, String cajeroUsername, LocalDateTime fechaApertura, double fondoInicial) {
        this.id = id; this.cajeroUsername = cajeroUsername;
        this.fechaApertura = fechaApertura; this.fondoInicial = fondoInicial; this.abierto = true;
    }
    public double getEfectivoEsperadoEnCaja() {
        return Math.round((fondoInicial + totalEfectivoVentas + totalAmortizacionesEfectivo) * 100.0) / 100.0;
    }
    public int getId() { return id; }
    public String getCajeroUsername() { return cajeroUsername; }
    public LocalDateTime getFechaApertura() { return fechaApertura; }
    public LocalDateTime getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(LocalDateTime v) { this.fechaCierre = v; }
    public double getFondoInicial() { return fondoInicial; }
    public double getTotalEfectivoVentas() { return totalEfectivoVentas; }
    public void addEfectivoVentas(double m) { this.totalEfectivoVentas = Math.round((this.totalEfectivoVentas + m) * 100.0) / 100.0; }
    public double getTotalYapePlin() { return totalYapePlin; }
    public void addYapePlin(double m) { this.totalYapePlin = Math.round((this.totalYapePlin + m) * 100.0) / 100.0; }
    public double getTotalTarjeta() { return totalTarjeta; }
    public void addTarjeta(double m) { this.totalTarjeta = Math.round((this.totalTarjeta + m) * 100.0) / 100.0; }
    public double getTotalCreditoFiado() { return totalCreditoFiado; }
    public void addCreditoFiado(double m) { this.totalCreditoFiado = Math.round((this.totalCreditoFiado + m) * 100.0) / 100.0; }
    public double getTotalAmortizacionesEfectivo() { return totalAmortizacionesEfectivo; }
    public void addAmortizacionEfectivo(double m) { this.totalAmortizacionesEfectivo = Math.round((this.totalAmortizacionesEfectivo + m) * 100.0) / 100.0; }
    public double getEfectivoContadoReal() { return efectivoContadoReal; }
    public void setEfectivoContadoReal(double v) { this.efectivoContadoReal = v; }
    public double getDiferenciaArqueo() { return diferenciaArqueo; }
    public void setDiferenciaArqueo(double v) { this.diferenciaArqueo = v; }
    public String getJustificacionDescuadre() { return justificacionDescuadre; }
    public void setJustificacionDescuadre(String v) { this.justificacionDescuadre = v; }
    public boolean isAbierto() { return abierto; }
    public void setAbierto(boolean v) { this.abierto = v; }
}
