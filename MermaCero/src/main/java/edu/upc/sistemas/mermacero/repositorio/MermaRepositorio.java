package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Merma;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface MermaRepositorio extends JpaRepository<Merma, Long> {

    @EntityGraph(attributePaths = {"insumo", "lote", "usuario"})
    List<Merma> findByFechaOrderByIdDesc(LocalDate fecha);

    @Query("select new edu.upc.sistemas.mermacero.repositorio.MermaAgrupada("
            + "i.id, i.nombre, i.unidadMedida, m.motivo, sum(m.cantidad), sum(m.costo)) "
            + "from Merma m join m.insumo i "
            + "where m.fecha between :desde and :hasta "
            + "group by i.id, i.nombre, i.unidadMedida, m.motivo "
            + "order by sum(m.costo) desc, i.nombre asc, m.motivo asc")
    List<MermaAgrupada> agruparPorInsumoYMotivo(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    @Query("select new edu.upc.sistemas.mermacero.repositorio.TotalMermas(sum(m.costo), count(m)) "
            + "from Merma m where m.fecha between :desde and :hasta")
    TotalMermas totalEntreFechas(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}
