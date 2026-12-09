package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Lote;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoteRepositorio extends JpaRepository<Lote, Long> {

    boolean existsByInsumoId(Long insumoId);
}
