package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Insumo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InsumoRepositorio extends JpaRepository<Insumo, Long> {
}
