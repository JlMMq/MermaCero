package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Lote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LoteRepositorio extends JpaRepository<Lote, Long> {

    boolean existsByInsumoId(Long insumoId);

    @Query("select l from Lote l join fetch l.insumo where l.cantidadDisponible > 0 "
            + "and l.fechaVencimiento <= :limite order by l.fechaVencimiento asc, l.id asc")
    List<Lote> findPorVencer(@Param("limite") LocalDate limite);

    @Query("select l from Lote l join fetch l.insumo where l.insumo.id = :insumoId and l.cantidadDisponible > 0 "
            + "order by l.fechaVencimiento asc, l.id asc")
    List<Lote> findConStockPorInsumo(@Param("insumoId") Long insumoId);

    @Query("select l from Lote l where l.insumo.id = :insumoId and l.cantidadDisponible > 0 "
            + "and l.fechaVencimiento >= :hoy order by l.fechaVencimiento asc, l.id asc")
    List<Lote> findDisponiblesFefo(@Param("insumoId") Long insumoId, @Param("hoy") LocalDate hoy);
}
