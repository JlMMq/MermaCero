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

    private Merma guardarMerma(Fixture f, LocalDate fecha) {
        return entityManager.persist(new Merma(
                f.insumo(), f.lote(), new BigDecimal("1.000"), MotivoMerma.DETERIORO, new BigDecimal("2.00"), fecha, f.usuario()));
    }
}
