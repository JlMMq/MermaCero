package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Venta;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VentaRepositorio extends JpaRepository<Venta, Long> {

    @EntityGraph(attributePaths = {"detalles", "detalles.plato", "usuario"})
    @Query("select v from Venta v where v.id = :id")
    Optional<Venta> buscarConDetallesPorId(@Param("id") Long id);

    @EntityGraph(attributePaths = {"detalles", "detalles.plato", "usuario"})
    @Query("select v from Venta v where v.fechaHora >= :desde and v.fechaHora < :hasta order by v.fechaHora desc")
    List<Venta> buscarPorRangoDeFechaHora(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
