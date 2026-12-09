package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Merma;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface MermaRepositorio extends JpaRepository<Merma, Long> {

    @EntityGraph(attributePaths = {"insumo", "lote", "usuario"})
    List<Merma> findByFechaOrderByIdDesc(LocalDate fecha);
}
