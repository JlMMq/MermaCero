package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Insumo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface InsumoRepositorio extends JpaRepository<Insumo, Long> {

    @Query("select i from Insumo i where i.stockActual <= i.stockMinimo order by i.nombre")
    List<Insumo> findAlertasStock();

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
