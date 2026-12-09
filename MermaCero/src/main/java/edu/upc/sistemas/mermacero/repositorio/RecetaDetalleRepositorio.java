package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.RecetaDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecetaDetalleRepositorio extends JpaRepository<RecetaDetalle, Long> {

    boolean existsByInsumoId(Long insumoId);
}
