package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Compra;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.Proveedor;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class LoteRepositorioTest {

    @Autowired
    private LoteRepositorio loteRepositorio;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void debeListarLosLotesDisponiblesOrdenadosPorFechaDeVencimiento() {
        Insumo papa = guardarInsumo("Papa amarilla");
        Compra compra = guardarCompra();
        Lote venceDespues = guardarLote(compra, papa, "10.000", 20);
        Lote venceAntes = guardarLote(compra, papa, "4.000", 5);
        Lote venceEnMedio = guardarLote(compra, papa, "6.000", 10);

        List<Lote> lotes = loteRepositorio.findDisponiblesFefo(papa.getId(), LocalDate.now());

        assertThat(lotes).containsExactly(venceAntes, venceEnMedio, venceDespues);
    }

    @Test
    void debeIgnorarLosLotesVencidosYLosQueNoTienenCantidadDisponible() {
        Insumo papa = guardarInsumo("Papa amarilla");
        Compra compra = guardarCompra();
        guardarLote(compra, papa, "5.000", -1);
        Lote agotado = guardarLote(compra, papa, "5.000", 8);
        agotado.setCantidadDisponible(BigDecimal.ZERO);
        Lote vigente = guardarLote(compra, papa, "5.000", 15);
        Lote venceHoy = guardarLote(compra, papa, "2.000", 0);
        entityManager.flush();

        List<Lote> lotes = loteRepositorio.findDisponiblesFefo(papa.getId(), LocalDate.now());

        assertThat(lotes).containsExactly(venceHoy, vigente);
    }

    @Test
    void debeListarSoloLosLotesDelInsumoIndicado() {
        Insumo papa = guardarInsumo("Papa amarilla");
        Insumo arroz = guardarInsumo("Arroz");
        Compra compra = guardarCompra();
        Lote lotePapa = guardarLote(compra, papa, "5.000", 10);
        guardarLote(compra, arroz, "5.000", 10);

        List<Lote> lotes = loteRepositorio.findDisponiblesFefo(papa.getId(), LocalDate.now());

        assertThat(lotes).containsExactly(lotePapa);
    }

    @Test
    void debeListarLosLotesPorVencerOrdenadosPorFecha() {
        Insumo papa = guardarInsumo("Papa amarilla");
        Compra compra = guardarCompra();
        Lote venceEnSeis = guardarLote(compra, papa, "5.000", 6);
        Lote venceEnDos = guardarLote(compra, papa, "5.000", 2);
        Lote venceEnCuatro = guardarLote(compra, papa, "5.000", 4);

        List<Lote> lotes = loteRepositorio.findPorVencer(LocalDate.now().plusDays(7));

        assertThat(lotes).containsExactly(venceEnDos, venceEnCuatro, venceEnSeis);
    }

    @Test
    void debeIncluirLosLotesYaVencidosEnLosPorVencer() {
        Insumo papa = guardarInsumo("Papa amarilla");
        Compra compra = guardarCompra();
        Lote vencido = guardarLote(compra, papa, "5.000", -3);
        Lote vigente = guardarLote(compra, papa, "5.000", 3);

        List<Lote> lotes = loteRepositorio.findPorVencer(LocalDate.now().plusDays(7));

        assertThat(lotes).containsExactly(vencido, vigente);
    }

    @Test
    void debeExcluirLosLotesSinCantidadDisponibleDeLosPorVencer() {
        Insumo papa = guardarInsumo("Papa amarilla");
        Compra compra = guardarCompra();
        Lote agotado = guardarLote(compra, papa, "5.000", 2);
        agotado.setCantidadDisponible(BigDecimal.ZERO);
        Lote conStock = guardarLote(compra, papa, "5.000", 3);
        entityManager.flush();

        List<Lote> lotes = loteRepositorio.findPorVencer(LocalDate.now().plusDays(7));

        assertThat(lotes).containsExactly(conStock);
    }

    @Test
    void debeExcluirLosLotesQueVencenDespuesDelLimiteEIncluirElDiaLimite() {
        Insumo papa = guardarInsumo("Papa amarilla");
        Compra compra = guardarCompra();
        Lote enElLimite = guardarLote(compra, papa, "5.000", 7);
        guardarLote(compra, papa, "5.000", 8);

        List<Lote> lotes = loteRepositorio.findPorVencer(LocalDate.now().plusDays(7));

        assertThat(lotes).containsExactly(enElLimite);
    }

    @Test
    void debeListarLosLotesConStockDeUnInsumoIncluidosLosVencidosOrdenadosPorVencimiento() {
        Insumo papa = guardarInsumo("Papa amarilla");
        Insumo arroz = guardarInsumo("Arroz");
        Compra compra = guardarCompra();
        Lote vigente = guardarLote(compra, papa, "5.000", 10);
        Lote vencido = guardarLote(compra, papa, "5.000", -4);
        Lote agotado = guardarLote(compra, papa, "5.000", 2);
        agotado.setCantidadDisponible(BigDecimal.ZERO);
        guardarLote(compra, arroz, "5.000", 3);
        entityManager.flush();

        List<Lote> lotes = loteRepositorio.findConStockPorInsumo(papa.getId());

        assertThat(lotes).containsExactly(vencido, vigente);
    }

    @Test
    void debeDevolverUnaListaVaciaCuandoElInsumoNoTieneLotesConStock() {
        List<Lote> lotes = loteRepositorio.findConStockPorInsumo(999L);

        assertThat(lotes).isEmpty();
    }

    private Insumo guardarInsumo(String nombre) {
        return entityManager.persist(new Insumo(nombre, UnidadMedida.KG, "Varios", BigDecimal.ONE));
    }

    private Compra guardarCompra() {
        Rol rol = entityManager.persist(new Rol("ADMINISTRADOR"));
        Usuario usuario = entityManager.persist(new Usuario("Administrador", "admin@mermacero.pe", "hash-de-prueba", rol));
        Proveedor proveedor = entityManager.persist(new Proveedor("20512345678", "Distribuidora Andina S.A.C."));
        return entityManager.persist(new Compra(LocalDate.now(), proveedor, usuario));
    }

    private Lote guardarLote(Compra compra, Insumo insumo, String cantidad, int diasParaVencer) {
        Lote lote = new Lote(insumo, new BigDecimal(cantidad), new BigDecimal("2.0000"), LocalDate.now().plusDays(diasParaVencer));
        compra.agregarLote(lote);
        return entityManager.persist(lote);
    }
}
