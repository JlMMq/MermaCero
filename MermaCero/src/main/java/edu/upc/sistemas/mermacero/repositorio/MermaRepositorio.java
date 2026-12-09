package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Merma;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MermaRepositorio extends JpaRepository<Merma, Long> {
}
