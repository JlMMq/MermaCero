package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Plato;
import edu.upc.sistemas.mermacero.modelo.RecetaDetalle;
import edu.upc.sistemas.mermacero.repositorio.InsumoRepositorio;
import edu.upc.sistemas.mermacero.repositorio.PlatoRepositorio;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PlatoServicio {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final PlatoRepositorio platoRepositorio;
    private final InsumoRepositorio insumoRepositorio;

    public PlatoServicio(PlatoRepositorio platoRepositorio, InsumoRepositorio insumoRepositorio) {
        this.platoRepositorio = platoRepositorio;
        this.insumoRepositorio = insumoRepositorio;
    }

    @Transactional
    public Plato registrar(String nombre, String categoria, BigDecimal precioVenta) {
        validarPrecio(precioVenta);
        if (platoRepositorio.existsByNombreIgnoreCase(nombre)) {
            throw new RecursoDuplicadoException("Ya existe un plato con el nombre " + nombre + ".");
        }
        return platoRepositorio.save(new Plato(nombre, categoria, precioVenta));
    }

    @Transactional(readOnly = true)
    public List<Plato> listar() {
        return platoRepositorio.findAll(Sort.by("nombre"));
    }

    @Transactional(readOnly = true)
    public Plato buscarPorId(Long id) {
        return buscarPlato(id);
    }

    @Transactional
    public Plato actualizar(Long id, String nombre, String categoria, BigDecimal precioVenta) {
        Plato plato = buscarPlato(id);
        validarPrecio(precioVenta);
        if (platoRepositorio.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new RecursoDuplicadoException("Ya existe un plato con el nombre " + nombre + ".");
        }
        plato.setNombre(nombre);
        plato.setCategoria(categoria);
        plato.setPrecioVenta(precioVenta);
        return platoRepositorio.save(plato);
    }

    @Transactional
    public CostoPlato definirReceta(Long platoId, List<ItemReceta> items) {
        Plato plato = buscarPlato(platoId);
        validarInsumosNoRepetidos(items);
        List<RecetaDetalle> detalles = items.stream()
                .map(item -> new RecetaDetalle(buscarInsumo(item.insumoId()), item.cantidad()))
                .toList();
        plato.getReceta().clear();
        platoRepositorio.flush();
        detalles.forEach(plato::agregarRecetaDetalle);
        platoRepositorio.save(plato);
        return calcularCosto(plato);
    }

    @Transactional(readOnly = true)
    public CostoPlato calcularCosto(Long platoId) {
        return calcularCosto(buscarPlato(platoId));
    }

    public CostoPlato calcularCosto(Plato plato) {
        List<CostoPlato.LineaCosto> lineas = plato.getReceta().stream()
                .map(detalle -> new CostoPlato.LineaCosto(
                        detalle.getInsumo(),
                        detalle.getCantidad(),
                        subtotalSinRedondear(detalle).setScale(2, RoundingMode.HALF_UP)))
                .toList();
        BigDecimal costo = plato.getReceta().stream()
                .map(this::subtotalSinRedondear)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal margen = null;
        if (!plato.getReceta().isEmpty()) {
            margen = plato.getPrecioVenta().subtract(costo)
                    .multiply(CIEN)
                    .divide(plato.getPrecioVenta(), 2, RoundingMode.HALF_UP);
        }
        return new CostoPlato(plato, lineas, costo.setScale(2, RoundingMode.HALF_UP), margen);
    }

    private BigDecimal subtotalSinRedondear(RecetaDetalle detalle) {
        return detalle.getCantidad().multiply(detalle.getInsumo().getCostoUnitario());
    }

    private Plato buscarPlato(Long id) {
        return platoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un plato con el ID " + id + "."));
    }

    private Insumo buscarInsumo(Long id) {
        return insumoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un insumo con el ID " + id + "."));
    }

    private void validarPrecio(BigDecimal precioVenta) {
        if (precioVenta == null || precioVenta.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SolicitudInvalidaException("El precio de venta debe ser mayor que 0.");
        }
    }

    private void validarInsumosNoRepetidos(List<ItemReceta> items) {
        Set<Long> vistos = new HashSet<>();
        for (ItemReceta item : items) {
            if (!vistos.add(item.insumoId())) {
                throw new SolicitudInvalidaException(
                        "El insumo con el ID " + item.insumoId() + " está repetido en la receta.");
            }
        }
    }
}
