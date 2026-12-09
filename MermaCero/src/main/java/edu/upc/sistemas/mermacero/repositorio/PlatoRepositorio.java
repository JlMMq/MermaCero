package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Plato;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlatoRepositorio extends JpaRepository<Plato, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    @Override
    @EntityGraph(attributePaths = {"receta", "receta.insumo"})
    Optional<Plato> findById(Long id);

    @Override
    @EntityGraph(attributePaths = {"receta", "receta.insumo"})
    List<Plato> findAll(Sort sort);
}
