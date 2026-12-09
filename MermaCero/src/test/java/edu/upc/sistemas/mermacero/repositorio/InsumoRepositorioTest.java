package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class InsumoRepositorioTest {

    @Autowired
    private InsumoRepositorio insumoRepositorio;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void debeListarLosInsumosConStockIgualOMenorAlMinimo() {
        Insumo menor = guardarInsumo("Cebolla roja", "3.000", "10.000");
        Insumo igual = guardarInsumo("Arroz", "15.000", "15.000");
        guardarInsumo("Papa amarilla", "40.000", "15.000");

        List<Insumo> alertas = insumoRepositorio.findAlertasStock();

        assertThat(alertas).containsExactlyInAnyOrder(menor, igual);
    }

    @Test
    void debeListarLasAlertasOrdenadasPorNombre() {
        Insumo zanahoria = guardarInsumo("Zanahoria", "1.000", "5.000");
        Insumo ajo = guardarInsumo("Ajo", "1.000", "5.000");
        Insumo limon = guardarInsumo("Limón", "1.000", "5.000");

        List<Insumo> alertas = insumoRepositorio.findAlertasStock();

        assertThat(alertas).containsExactly(ajo, limon, zanahoria);
    }

    @Test
    void debeQuitarElInsumoDeLasAlertasCuandoSeRepone() {
        Insumo pollo = guardarInsumo("Pollo", "2.000", "10.000");
        assertThat(insumoRepositorio.findAlertasStock()).containsExactly(pollo);

        pollo.setStockActual(new BigDecimal("25.000"));
        entityManager.flush();

        assertThat(insumoRepositorio.findAlertasStock()).isEmpty();
    }

    private Insumo guardarInsumo(String nombre, String stockActual, String stockMinimo) {
        Insumo insumo = new Insumo(nombre, UnidadMedida.KG, "Varios", new BigDecimal(stockMinimo));
        insumo.setStockActual(new BigDecimal(stockActual));
        return entityManager.persist(insumo);
    }
}
