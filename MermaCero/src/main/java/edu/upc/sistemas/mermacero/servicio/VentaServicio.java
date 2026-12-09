package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.ReglaNegocioException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.EstadoVenta;
import edu.upc.sistemas.mermacero.modelo.Plato;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.modelo.Venta;
import edu.upc.sistemas.mermacero.modelo.VentaDetalle;
import edu.upc.sistemas.mermacero.repositorio.PlatoRepositorio;
import edu.upc.sistemas.mermacero.repositorio.UsuarioRepositorio;
import edu.upc.sistemas.mermacero.repositorio.VentaRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class VentaServicio {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final BigDecimal TOTAL_MAXIMO = new BigDecimal("99999999.99");

    private final VentaRepositorio ventaRepositorio;
    private final PlatoRepositorio platoRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;
    private final InventarioServicio inventarioServicio;

    public VentaServicio(VentaRepositorio ventaRepositorio, PlatoRepositorio platoRepositorio,
                         UsuarioRepositorio usuarioRepositorio, InventarioServicio inventarioServicio) {
        this.ventaRepositorio = ventaRepositorio;
        this.platoRepositorio = platoRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
        this.inventarioServicio = inventarioServicio;
    }

    @Transactional
    public Venta registrar(List<ItemVenta> items, String emailUsuario) {
        validarItems(items);
        Usuario usuario = buscarUsuario(emailUsuario);
        Venta venta = new Venta(LocalDateTime.now(), usuario);
        for (ItemVenta item : items) {
            Plato plato = buscarPlatoVendible(item.platoId());
            venta.agregarDetalle(new VentaDetalle(plato, item.cantidad(), plato.getPrecioVenta()));
        }
        venta.setTotal(calcularTotal(venta));
        inventarioServicio.descontarPorVenta(venta);
        return ventaRepositorio.save(venta);
    }

    @Transactional
    public Venta anular(Long id, String motivo) {
        Venta venta = ventaRepositorio.buscarConDetallesPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una venta con el ID " + id + "."));
        validarAnulable(venta);
        inventarioServicio.restituirPorAnulacion(venta);
        venta.setEstado(EstadoVenta.ANULADA);
        venta.setMotivoAnulacion(motivo);
        venta.setFechaAnulacion(LocalDateTime.now());
        return venta;
    }

    @Transactional(readOnly = true)
    public List<Venta> listarPorFecha(LocalDate fecha) {
        LocalDate dia = fecha != null ? fecha : LocalDate.now();
        return ventaRepositorio.buscarPorRangoDeFechaHora(dia.atStartOfDay(), dia.plusDays(1).atStartOfDay());
    }

    private void validarItems(List<ItemVenta> items) {
        if (items == null || items.isEmpty()) {
            throw new SolicitudInvalidaException("La venta debe tener al menos un plato.");
        }
        Set<Long> vistos = new HashSet<>();
        for (ItemVenta item : items) {
            if (!vistos.add(item.platoId())) {
                throw new SolicitudInvalidaException(
                        "El plato con el ID " + item.platoId() + " está repetido en la venta.");
            }
        }
    }

    private void validarAnulable(Venta venta) {
        if (venta.getEstado() == EstadoVenta.ANULADA) {
            throw new ReglaNegocioException("La venta " + venta.getId() + " ya fue anulada.");
        }
        LocalDate dia = venta.getFechaHora().toLocalDate();
        if (dia.isBefore(LocalDate.now())) {
            throw new ReglaNegocioException("Solo se pueden anular ventas del día de hoy; la venta "
                    + venta.getId() + " es del " + dia.format(FORMATO_FECHA) + ".");
        }
    }

    private Plato buscarPlatoVendible(Long id) {
        Plato plato = platoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un plato con el ID " + id + "."));
        if (!plato.isActivo()) {
            throw new ReglaNegocioException("El plato " + plato.getNombre() + " no está activo.");
        }
        if (plato.getReceta().isEmpty()) {
            throw new ReglaNegocioException("El plato " + plato.getNombre() + " no tiene receta definida.");
        }
        return plato;
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepositorio.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un usuario con el email " + email + "."));
    }

    private BigDecimal calcularTotal(Venta venta) {
        BigDecimal total = venta.getDetalles().stream()
                .map(detalle -> detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(detalle.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        if (total.compareTo(TOTAL_MAXIMO) > 0) {
            throw new SolicitudInvalidaException("El total de la venta no puede superar 99999999.99.");
        }
        return total;
    }
}
