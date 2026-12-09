package edu.upc.sistemas.mermacero.repositorio;

import edu.upc.sistemas.mermacero.modelo.Compra;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.Merma;
import edu.upc.sistemas.mermacero.modelo.MotivoMerma;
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
class MermaRepositorioTest {

    @Autowired
    private MermaRepositorio mermaRepositorio;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void debeListarSoloLasMermasDeLaFechaIndicada() {
        Fixture f = prepararFixture();
        Merma deHoy = guardarMerma(f, LocalDate.now());
        guardarMerma(f, LocalDate.now().minusDays(1));
        entityManager.flush();
        entityManager.clear();

        List<Merma> mermas = mermaRepositorio.findByFechaOrderByIdDesc(LocalDate.now());

        assertThat(mermas).extracting(Merma::getId).containsExactly(deHoy.getId());
    }

    @Test
    void debeListarLasMermasDelDiaDeLaMasRecienteALaMasAntigua() {
        Fixture f = prepararFixture();
        Merma primera = guardarMerma(f, LocalDate.now());
        Merma segunda = guardarMerma(f, LocalDate.now());
        Merma tercera = guardarMerma(f, LocalDate.now());
        entityManager.flush();
        entityManager.clear();

        List<Merma> mermas = mermaRepositorio.findByFechaOrderByIdDesc(LocalDate.now());

        assertThat(mermas).extracting(Merma::getId)
                .containsExactly(tercera.getId(), segunda.getId(), primera.getId());
        assertThat(mermas.get(0).getInsumo().getNombre()).isEqualTo("Papa amarilla");
        assertThat(mermas.get(0).getUsuario().getNombre()).isEqualTo("Cocinero");
    }

    @Test
    void debeAgruparLasMermasPorInsumoYMotivoSumandoCantidadYCosto() {
        Fixture f = prepararFixture();
        Insumo arroz = entityManager.persist(new Insumo("Arroz", UnidadMedida.KG, "Varios", BigDecimal.ONE));
        guardarMerma(f, f.insumo(), MotivoMerma.DETERIORO, "1.000", "2.00", LocalDate.now());
        guardarMerma(f, f.insumo(), MotivoMerma.DETERIORO, "2.000", "3.00", LocalDate.now());
        guardarMerma(f, f.insumo(), MotivoMerma.VENCIMIENTO, "1.500", "10.00", LocalDate.now());
        guardarMerma(f, arroz, MotivoMerma.OTRO, "4.000", "1.00", LocalDate.now());

        List<MermaAgrupada> filas = mermaRepositorio.agruparPorInsumoYMotivo(
                LocalDate.now().minusDays(1), LocalDate.now());

        assertThat(filas).hasSize(3);
        assertThat(filas.get(0).insumoNombre()).isEqualTo("Papa amarilla");
        assertThat(filas.get(0).motivo()).isEqualTo(MotivoMerma.VENCIMIENTO);
        assertThat(filas.get(0).cantidad()).isEqualByComparingTo("1.500");
        assertThat(filas.get(0).costo()).isEqualByComparingTo("10.00");
        assertThat(filas.get(0).unidadMedida()).isEqualTo(UnidadMedida.KG);
        assertThat(filas.get(1).insumoId()).isEqualTo(f.insumo().getId());
        assertThat(filas.get(1).motivo()).isEqualTo(MotivoMerma.DETERIORO);
        assertThat(filas.get(1).cantidad()).isEqualByComparingTo("3.000");
        assertThat(filas.get(1).costo()).isEqualByComparingTo("5.00");
        assertThat(filas.get(2).insumoNombre()).isEqualTo("Arroz");
        assertThat(filas.get(2).costo()).isEqualByComparingTo("1.00");
    }

    @Test
    void debeIncluirLosDosExtremosDelRangoYExcluirLasMermasFueraDeEl() {
        Fixture f = prepararFixture();
        LocalDate desde = LocalDate.now().minusDays(5);
        LocalDate hasta = LocalDate.now().minusDays(2);
        guardarMerma(f, f.insumo(), MotivoMerma.OTRO, "1.000", "1.00", desde.minusDays(1));
        guardarMerma(f, f.insumo(), MotivoMerma.DETERIORO, "1.000", "2.00", desde);
        guardarMerma(f, f.insumo(), MotivoMerma.VENCIMIENTO, "1.000", "4.00", hasta);
        guardarMerma(f, f.insumo(), MotivoMerma.ERROR_PREPARACION, "1.000", "8.00", hasta.plusDays(1));

        List<MermaAgrupada> filas = mermaRepositorio.agruparPorInsumoYMotivo(desde, hasta);

        assertThat(filas).extracting(MermaAgrupada::motivo)
                .containsExactly(MotivoMerma.VENCIMIENTO, MotivoMerma.DETERIORO);
    }

    @Test
    void debeDevolverUnaListaVaciaCuandoNoHayMermasEnElRango() {
        Fixture f = prepararFixture();
        guardarMerma(f, f.insumo(), MotivoMerma.OTRO, "1.000", "1.00", LocalDate.now().minusDays(30));

        List<MermaAgrupada> filas = mermaRepositorio.agruparPorInsumoYMotivo(
                LocalDate.now().minusDays(7), LocalDate.now());

        assertThat(filas).isEmpty();
    }

    @Test
    void debeTotalizarElCostoYLaCantidadDeMermasEntreFechas() {
        Fixture f = prepararFixture();
        guardarMerma(f, f.insumo(), MotivoMerma.DETERIORO, "1.000", "2.50", LocalDate.now());
        guardarMerma(f, f.insumo(), MotivoMerma.VENCIMIENTO, "1.000", "7.50", LocalDate.now());
        guardarMerma(f, f.insumo(), MotivoMerma.OTRO, "1.000", "99.00", LocalDate.now().minusDays(40));

        TotalMermas total = mermaRepositorio.totalEntreFechas(LocalDate.now().minusDays(1), LocalDate.now());

        assertThat(total.costo()).isEqualByComparingTo("10.00");
        assertThat(total.cantidad()).isEqualTo(2L);
    }

    @Test
    void debeDevolverCostoNuloYCantidadCeroCuandoNoHayMermasEntreFechas() {
        TotalMermas total = mermaRepositorio.totalEntreFechas(LocalDate.now().minusDays(1), LocalDate.now());

        assertThat(total.costo()).isNull();
        assertThat(total.cantidad()).isZero();
    }

    private record Fixture(Insumo insumo, Lote lote, Usuario usuario) {
    }

    private Fixture prepararFixture() {
        Insumo insumo = entityManager.persist(new Insumo("Papa amarilla", UnidadMedida.KG, "Varios", BigDecimal.ONE));
        Rol rol = entityManager.persist(new Rol("COCINERO"));
        Usuario usuario = entityManager.persist(new Usuario("Cocinero", "cocina@mermacero.pe", "hash-de-prueba", rol));
        Proveedor proveedor = entityManager.persist(new Proveedor("20512345678", "Distribuidora Andina S.A.C."));
        Compra compra = entityManager.persist(new Compra(LocalDate.now(), proveedor, usuario));
        Lote lote = new Lote(insumo, new BigDecimal("10.000"), new BigDecimal("2.0000"), LocalDate.now().plusDays(10));
        compra.agregarLote(lote);
        entityManager.persist(lote);
        return new Fixture(insumo, lote, usuario);
    }

    private Merma guardarMerma(Fixture f, Insumo insumo, MotivoMerma motivo, String cantidad, String costo, LocalDate fecha) {
        return entityManager.persist(new Merma(
                insumo, f.lote(), new BigDecimal(cantidad), motivo, new BigDecimal(costo), fecha, f.usuario()));
    }

    private Merma guardarMerma(Fixture f, LocalDate fecha) {
        return entityManager.persist(new Merma(
                f.insumo(), f.lote(), new BigDecimal("1.000"), MotivoMerma.DETERIORO, new BigDecimal("2.00"), fecha, f.usuario()));
    }
}
