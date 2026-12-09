package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Compra;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.Proveedor;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.repositorio.CompraRepositorio;
import edu.upc.sistemas.mermacero.repositorio.InsumoRepositorio;
import edu.upc.sistemas.mermacero.repositorio.ProveedorRepositorio;
import edu.upc.sistemas.mermacero.repositorio.UsuarioRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class CompraServicio {

    private static final BigDecimal TOTAL_MAXIMO = new BigDecimal("99999999.99");

    private final CompraRepositorio compraRepositorio;
    private final ProveedorRepositorio proveedorRepositorio;
    private final InsumoRepositorio insumoRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;

    public CompraServicio(CompraRepositorio compraRepositorio, ProveedorRepositorio proveedorRepositorio,
                          InsumoRepositorio insumoRepositorio, UsuarioRepositorio usuarioRepositorio) {
        this.compraRepositorio = compraRepositorio;
        this.proveedorRepositorio = proveedorRepositorio;
        this.insumoRepositorio = insumoRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
    }

    @Transactional
    public Compra registrar(Long proveedorId, LocalDate fecha, List<ItemCompra> items, String emailUsuario) {
        validarFecha(fecha);
        items.forEach(this::validarVencimiento);
        BigDecimal total = calcularTotal(items);
        Proveedor proveedor = buscarProveedor(proveedorId);
        Usuario usuario = buscarUsuario(emailUsuario);
        Compra compra = new Compra(fecha, proveedor, usuario);
        for (ItemCompra item : items) {
            Insumo insumo = buscarInsumo(item.insumoId());
            compra.agregarLote(new Lote(insumo, item.cantidad(), item.costoUnitario(), item.fechaVencimiento()));
            insumo.setStockActual(insumo.getStockActual().add(item.cantidad()));
            insumo.setCostoUnitario(item.costoUnitario());
        }
        compra.setTotal(total);
        return compraRepositorio.save(compra);
    }

    private void validarFecha(LocalDate fecha) {
        if (fecha.isAfter(LocalDate.now())) {
            throw new SolicitudInvalidaException("La fecha de la compra no puede ser futura.");
        }
    }

    private void validarVencimiento(ItemCompra item) {
        if (item.fechaVencimiento().isBefore(LocalDate.now())) {
            throw new SolicitudInvalidaException(
                    "El lote del insumo con el ID " + item.insumoId() + " ya está vencido.");
        }
    }

    private BigDecimal calcularTotal(List<ItemCompra> items) {
        BigDecimal total = items.stream()
                .map(item -> item.cantidad().multiply(item.costoUnitario()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        if (total.compareTo(TOTAL_MAXIMO) > 0) {
            throw new SolicitudInvalidaException("El total de la compra no puede superar 99999999.99.");
        }
        return total;
    }

    private Proveedor buscarProveedor(Long id) {
        return proveedorRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un proveedor con el ID " + id + "."));
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepositorio.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un usuario con el email " + email + "."));
    }

    private Insumo buscarInsumo(Long id) {
        return insumoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un insumo con el ID " + id + "."));
    }
}
