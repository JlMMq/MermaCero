package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.ReglaNegocioException;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.repositorio.InsumoRepositorio;
import edu.upc.sistemas.mermacero.repositorio.LoteRepositorio;
import edu.upc.sistemas.mermacero.repositorio.RecetaDetalleRepositorio;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class InsumoServicio {

    private final InsumoRepositorio insumoRepositorio;
    private final LoteRepositorio loteRepositorio;
    private final RecetaDetalleRepositorio recetaDetalleRepositorio;

    public InsumoServicio(InsumoRepositorio insumoRepositorio, LoteRepositorio loteRepositorio,
                          RecetaDetalleRepositorio recetaDetalleRepositorio) {
        this.insumoRepositorio = insumoRepositorio;
        this.loteRepositorio = loteRepositorio;
        this.recetaDetalleRepositorio = recetaDetalleRepositorio;
    }

    @Transactional
    public Insumo registrar(String nombre, UnidadMedida unidadMedida, String categoria, BigDecimal stockMinimo) {
        if (insumoRepositorio.existsByNombreIgnoreCase(nombre)) {
            throw new RecursoDuplicadoException("Ya existe un insumo con el nombre " + nombre + ".");
        }
        return insumoRepositorio.save(new Insumo(nombre, unidadMedida, categoria, stockMinimo));
    }

    @Transactional(readOnly = true)
    public List<Insumo> listar() {
        return insumoRepositorio.findAll(Sort.by("nombre"));
    }

    @Transactional(readOnly = true)
    public List<Insumo> listarAlertasStock() {
        return insumoRepositorio.findAlertasStock();
    }

    @Transactional(readOnly = true)
    public Insumo buscarPorId(Long id) {
        return buscarInsumo(id);
    }

    @Transactional
    public Insumo actualizar(Long id, String nombre, UnidadMedida unidadMedida, String categoria,
                             BigDecimal stockMinimo) {
        Insumo insumo = buscarInsumo(id);
        if (insumoRepositorio.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new RecursoDuplicadoException("Ya existe un insumo con el nombre " + nombre + ".");
        }
        insumo.setNombre(nombre);
        insumo.setUnidadMedida(unidadMedida);
        insumo.setCategoria(categoria);
        insumo.setStockMinimo(stockMinimo);
        return insumoRepositorio.save(insumo);
    }

    @Transactional
    public void eliminar(Long id) {
        Insumo insumo = buscarInsumo(id);
        if (loteRepositorio.existsByInsumoId(id)) {
            throw new ReglaNegocioException("No se puede eliminar el insumo porque tiene lotes registrados.");
        }
        if (recetaDetalleRepositorio.existsByInsumoId(id)) {
            throw new ReglaNegocioException("No se puede eliminar el insumo porque forma parte de una receta.");
        }
        insumoRepositorio.delete(insumo);
    }

    private Insumo buscarInsumo(Long id) {
        return insumoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un insumo con el ID " + id + "."));
    }
}
