package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Plato;
import edu.upc.sistemas.mermacero.repositorio.PlatoRepositorio;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PlatoServicio {

    private final PlatoRepositorio platoRepositorio;

    public PlatoServicio(PlatoRepositorio platoRepositorio) {
        this.platoRepositorio = platoRepositorio;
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

    private Plato buscarPlato(Long id) {
        return platoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un plato con el ID " + id + "."));
    }

    private void validarPrecio(BigDecimal precioVenta) {
        if (precioVenta == null || precioVenta.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SolicitudInvalidaException("El precio de venta debe ser mayor que 0.");
        }
    }
}
