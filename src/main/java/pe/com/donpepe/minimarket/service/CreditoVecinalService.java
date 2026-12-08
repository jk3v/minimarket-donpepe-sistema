package pe.com.donpepe.minimarket.service;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.*;
import pe.com.donpepe.minimarket.dao.*;
import pe.com.donpepe.minimarket.model.*;
import pe.com.donpepe.minimarket.security.SecurityService;
import java.time.LocalDateTime;

public class CreditoVecinalService {
    private static final Logger log = LoggerFactory.getLogger(CreditoVecinalService.class);
    private final ClienteVecinalDao clienteDao;
    private final TurnoCajaDao turnoDao;

    public CreditoVecinalService(ClienteVecinalDao clienteDao, TurnoCajaDao turnoDao) {
        this.clienteDao = Preconditions.checkNotNull(clienteDao);
        this.turnoDao = Preconditions.checkNotNull(turnoDao);
    }

    public void registrarNuevoCliente(String dni, String nombres, String direccion, String telefono, double limite) {
        SecurityService.validarDniPeruano(dni);
        Preconditions.checkArgument(StringUtils.isNotBlank(nombres), "Ingrese nombres y apellidos");
        Preconditions.checkArgument(limite >= 0, "El limite de credito no puede ser negativo");
        Preconditions.checkArgument(clienteDao.buscarPorDni(dni).isEmpty(), "Ya existe un cliente registrado con ese DNI");
        ClienteVecinal c = new ClienteVecinal(clienteDao.listarClientes().size() + 1, dni, nombres.trim(),
                StringUtils.defaultIfBlank(direccion, "La Molina"), StringUtils.defaultIfBlank(telefono, "-"), limite, 0.0);
        clienteDao.guardarCliente(c);
        log.info("Cliente registrado: DNI={} limite=S/.{}", SecurityService.maskDni(dni), limite);
    }

    public ClienteVecinal validarYCargarFiado(String dni, double montoFiado) {
        SecurityService.validarDniPeruano(dni);
        Preconditions.checkArgument(montoFiado > 0, "El monto debe ser mayor a 0");
        ClienteVecinal c = clienteDao.buscarPorDni(dni)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no registrado con DNI: " + dni));
        Preconditions.checkState(!c.isBloqueadoCredito(), "La linea de credito del cliente esta bloqueada");
        double nuevoSaldo = Math.round((c.getDeudaActual() + montoFiado) * 100.0) / 100.0;
        if (nuevoSaldo > c.getLimiteCredito()) {
            log.warn("Tope de credito superado: DNI={} deuda=S/.{} intento=S/.{} limite=S/.{}",
                    SecurityService.maskDni(dni), c.getDeudaActual(), montoFiado, c.getLimiteCredito());
            throw new IllegalStateException("El monto supera el credito disponible (S/. " + String.format("%.2f", c.getCreditoDisponible()) + ").");
        }
        c.setDeudaActual(nuevoSaldo);
        clienteDao.actualizarCliente(c);
        log.info("Fiado cargado: DNI={} monto=S/.{} saldo=S/.{}", SecurityService.maskDni(dni), montoFiado, nuevoSaldo);
        return c;
    }

    public AmortizacionCredito registrarAmortizacion(String dni, double monto, String medioPago, String obs) {
        SecurityService.validarDniPeruano(dni);
        Preconditions.checkArgument(monto > 0, "Ingrese un monto mayor a 0");
        Preconditions.checkArgument(StringUtils.isNotBlank(medioPago), "Seleccione el medio de pago");
        TurnoCaja turno = turnoDao.obtenerTurnoAbierto()
                .orElseThrow(() -> new IllegalStateException("Debe abrir un turno de caja antes de recibir abonos."));
        ClienteVecinal c = clienteDao.buscarPorDni(dni)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado."));
        Preconditions.checkArgument(c.getDeudaActual() > 0 && monto <= c.getDeudaActual(),
                "El abono no puede superar la deuda actual (S/. " + String.format("%.2f", c.getDeudaActual()) + ").");

        double anterior = c.getDeudaActual();
        double restante = Math.round((anterior - monto) * 100.0) / 100.0;
        c.setDeudaActual(restante);
        clienteDao.actualizarCliente(c);
        if ("EFECTIVO".equalsIgnoreCase(medioPago)) turno.addAmortizacionEfectivo(monto);
        else turno.addYapePlin(monto);
        turnoDao.actualizarTurno(turno);

        AmortizacionCredito a = new AmortizacionCredito(clienteDao.listarAmortizacionesPorDni(dni).size() + 1,
                dni, turno.getId(), LocalDateTime.now(), monto, medioPago.toUpperCase(),
                anterior, restante, StringUtils.defaultIfBlank(obs, "Abono en mostrador"));
        clienteDao.registrarAmortizacion(a);
        log.info("Abono registrado: DNI={} monto=S/.{} restante=S/.{}", SecurityService.maskDni(dni), monto, restante);
        return a;
    }

    public ImmutableList<ClienteVecinal> listarPadronClientes() { return ImmutableList.copyOf(clienteDao.listarClientes()); }
}
