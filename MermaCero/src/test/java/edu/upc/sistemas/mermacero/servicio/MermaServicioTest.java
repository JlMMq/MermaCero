package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.excepcion.StockInsuficienteException;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.Merma;
import edu.upc.sistemas.mermacero.modelo.MotivoMerma;
import edu.upc.sistemas.mermacero.modelo.Rol;
import edu.upc.sistemas.mermacero.modelo.UnidadMedida;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.repositorio.LoteRepositorio;
import edu.upc.sistemas.mermacero.repositorio.MermaAgrupada;
import edu.upc.sistemas.mermacero.repositorio.MermaRepositorio;
import edu.upc.sistemas.mermacero.repositorio.TotalMermas;
import edu.upc.sistemas.mermacero.repositorio.UsuarioRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MermaServicioTest {

    @Mock
    private MermaRepositorio mermaRepositorio;

    @Mock
    private LoteRepositorio loteRepositorio;

    @Mock
    private UsuarioRepositorio usuarioRepositorio;

    @InjectMocks
    private MermaServicio mermaServicio;

    @Test
    void debeRechazarLaMermaCuandoSuperaElStockDelLote() {
        Insumo papa = insumoDePrueba("Papa amarilla", "10.000");
        Lote lote = loteDePrueba(papa, "3.000", "3.5000", 5);
        when(loteRepositorio.findById(1L)).thenReturn(Optional.of(lote));
        when(usuarioRepositorio.findByEmailIgnoreCase("cocina@mermacero.pe")).thenReturn(Optional.of(cocineroDePrueba()));

        assertThatThrownBy(() -> mermaServicio.registrar(1L, new BigDecimal("5.000"), MotivoMerma.DETERIORO, "cocina@mermacero.pe"))
                .isInstanceOf(StockInsuficienteException.class)
                .hasMessage("Stock insuficiente en el lote 1 de Papa amarilla: se requieren 5.000 KG y solo hay 3.000 KG disponibles.");

        assertThat(lote.getCantidadDisponible()).isEqualByComparingTo("3.000");
        assertThat(papa.getStockActual()).isEqualByComparingTo("10.000");
        verify(mermaRepositorio, never()).save(any(Merma.class));
    }

    @Test
    void debeRegistrarLaMermaDescontandoElLoteYElInsumoYGuardandoElCosto() {
        Insumo papa = insumoDePrueba("Papa amarilla", "10.000");
        Lote lote = loteDePrueba(papa, "6.000", "3.5000", 5);
        when(loteRepositorio.findById(1L)).thenReturn(Optional.of(lote));
        when(usuarioRepositorio.findByEmailIgnoreCase("cocina@mermacero.pe")).thenReturn(Optional.of(cocineroDePrueba()));
        when(mermaRepositorio.save(any(Merma.class))).thenAnswer(inv -> inv.getArgument(0));

        Merma registrada = mermaServicio.registrar(1L, new BigDecimal("2.500"), MotivoMerma.DETERIORO, "cocina@mermacero.pe");

        ArgumentCaptor<Merma> captor = ArgumentCaptor.forClass(Merma.class);
        verify(mermaRepositorio).save(captor.capture());
        Merma guardada = captor.getValue();
        assertThat(guardada).isSameAs(registrada);
        assertThat(guardada.getInsumo()).isSameAs(papa);
        assertThat(guardada.getLote()).isSameAs(lote);
        assertThat(guardada.getCantidad()).isEqualByComparingTo("2.500");
        assertThat(guardada.getMotivo()).isEqualTo(MotivoMerma.DETERIORO);
        assertThat(guardada.getCosto()).isEqualByComparingTo("8.75");
        assertThat(guardada.getFecha()).isEqualTo(LocalDate.now());
        assertThat(guardada.getUsuario().getEmail()).isEqualTo("cocina@mermacero.pe");
        assertThat(lote.getCantidadDisponible()).isEqualByComparingTo("3.500");
        assertThat(papa.getStockActual()).isEqualByComparingTo("7.500");
    }

    @Test
    void debeRedondearElCostoDeLaMermaADosDecimalesHalfUp() {
        Insumo cebolla = insumoDePrueba("Cebolla roja", "5.000");
        Lote lote = loteDePrueba(cebolla, "5.000", "3.0000", 5);
        when(loteRepositorio.findById(1L)).thenReturn(Optional.of(lote));
        when(usuarioRepositorio.findByEmailIgnoreCase("cocina@mermacero.pe")).thenReturn(Optional.of(cocineroDePrueba()));
        when(mermaRepositorio.save(any(Merma.class))).thenAnswer(inv -> inv.getArgument(0));

        Merma registrada = mermaServicio.registrar(1L, new BigDecimal("0.335"), MotivoMerma.ERROR_PREPARACION, "cocina@mermacero.pe");

        assertThat(registrada.getCosto()).isEqualByComparingTo("1.01");
        assertThat(registrada.getCosto().scale()).isEqualTo(2);
    }

    @Test
    void debePermitirLaMermaPorTodoLoDisponibleDelLote() {
        Insumo papa = insumoDePrueba("Papa amarilla", "3.000");
        Lote lote = loteDePrueba(papa, "3.000", "2.0000", 5);
        when(loteRepositorio.findById(1L)).thenReturn(Optional.of(lote));
        when(usuarioRepositorio.findByEmailIgnoreCase("cocina@mermacero.pe")).thenReturn(Optional.of(cocineroDePrueba()));
        when(mermaRepositorio.save(any(Merma.class))).thenAnswer(inv -> inv.getArgument(0));

        mermaServicio.registrar(1L, new BigDecimal("3.000"), MotivoMerma.OTRO, "cocina@mermacero.pe");

        assertThat(lote.getCantidadDisponible()).isEqualByComparingTo("0.000");
        assertThat(papa.getStockActual()).isEqualByComparingTo("0.000");
    }

    @Test
    void debePermitirLaMermaDeUnLoteVencido() {
        Insumo leche = insumoDePrueba("Leche evaporada", "4.000");
        Lote lote = loteDePrueba(leche, "4.000", "5.0000", -3);
        when(loteRepositorio.findById(1L)).thenReturn(Optional.of(lote));
        when(usuarioRepositorio.findByEmailIgnoreCase("cocina@mermacero.pe")).thenReturn(Optional.of(cocineroDePrueba()));
        when(mermaRepositorio.save(any(Merma.class))).thenAnswer(inv -> inv.getArgument(0));

        Merma registrada = mermaServicio.registrar(1L, new BigDecimal("4.000"), MotivoMerma.VENCIMIENTO, "cocina@mermacero.pe");

        assertThat(registrada.getMotivo()).isEqualTo(MotivoMerma.VENCIMIENTO);
        assertThat(registrada.getCosto()).isEqualByComparingTo("20.00");
        assertThat(lote.getCantidadDisponible()).isEqualByComparingTo("0.000");
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteElLote() {
        when(loteRepositorio.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mermaServicio.registrar(99L, new BigDecimal("1.000"), MotivoMerma.OTRO, "cocina@mermacero.pe"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un lote con el ID 99.");

        verify(mermaRepositorio, never()).save(any(Merma.class));
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteElUsuarioDelToken() {
        Insumo papa = insumoDePrueba("Papa amarilla", "10.000");
        when(loteRepositorio.findById(1L)).thenReturn(Optional.of(loteDePrueba(papa, "3.000", "3.5000", 5)));
        when(usuarioRepositorio.findByEmailIgnoreCase("fantasma@mermacero.pe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mermaServicio.registrar(1L, new BigDecimal("1.000"), MotivoMerma.OTRO, "fantasma@mermacero.pe"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un usuario con el email fantasma@mermacero.pe.");

        verify(mermaRepositorio, never()).save(any(Merma.class));
    }

    @Test
    void debeListarLasMermasDeLaFechaIndicada() {
        LocalDate fecha = LocalDate.of(2026, 12, 8);
        List<Merma> mermas = List.of();
        when(mermaRepositorio.findByFechaOrderByIdDesc(fecha)).thenReturn(mermas);

        List<Merma> resultado = mermaServicio.listarPorFecha(fecha);

        assertThat(resultado).isSameAs(mermas);
    }

    @Test
    void debeListarLasMermasDeHoyCuandoNoSeIndicaLaFecha() {
        List<Merma> mermas = List.of();
        when(mermaRepositorio.findByFechaOrderByIdDesc(LocalDate.now())).thenReturn(mermas);

        List<Merma> resultado = mermaServicio.listarPorFecha(null);

        assertThat(resultado).isSameAs(mermas);
    }

    @Test
    void debeAgruparLasMermasPorInsumoYMotivo() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);
        List<MermaAgrupada> filas = List.of(
                new MermaAgrupada(1L, "Papa amarilla", UnidadMedida.KG, MotivoMerma.VENCIMIENTO,
                        new BigDecimal("10.000"), new BigDecimal("40.00")),
                new MermaAgrupada(2L, "Arroz", UnidadMedida.KG, MotivoMerma.VENCIMIENTO,
                        new BigDecimal("3.000"), new BigDecimal("12.00")),
                new MermaAgrupada(1L, "Papa amarilla", UnidadMedida.KG, MotivoMerma.DETERIORO,
                        new BigDecimal("2.000"), new BigDecimal("8.00")));
        when(mermaRepositorio.agruparPorInsumoYMotivo(desde, hasta)).thenReturn(filas);

        ReporteMermas reporte = mermaServicio.reportar(desde, hasta);

        assertThat(reporte.desde()).isEqualTo(desde);
        assertThat(reporte.hasta()).isEqualTo(hasta);
        assertThat(reporte.filas()).isSameAs(filas);
        assertThat(reporte.costoTotal()).isEqualByComparingTo("60.00");
        assertThat(reporte.porMotivo()).hasSize(2);
        assertThat(reporte.porMotivo().get(0).motivo()).isEqualTo(MotivoMerma.VENCIMIENTO);
        assertThat(reporte.porMotivo().get(0).costo()).isEqualByComparingTo("52.00");
        assertThat(reporte.porMotivo().get(1).motivo()).isEqualTo(MotivoMerma.DETERIORO);
        assertThat(reporte.porMotivo().get(1).costo()).isEqualByComparingTo("8.00");
    }

    @Test
    void debeRechazarElReporteCuandoLaFechaInicialEsMayorQueLaFinal() {
        assertThatThrownBy(() -> mermaServicio.reportar(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 9)))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("La fecha inicial no puede ser mayor que la final.");

        verify(mermaRepositorio, never()).agruparPorInsumoYMotivo(any(LocalDate.class), any(LocalDate.class));
    }

    @Test
    void debePermitirElReporteDeUnSoloDia() {
        LocalDate dia = LocalDate.of(2026, 12, 9);
        when(mermaRepositorio.agruparPorInsumoYMotivo(dia, dia)).thenReturn(List.of());

        ReporteMermas reporte = mermaServicio.reportar(dia, dia);

        assertThat(reporte.desde()).isEqualTo(dia);
        assertThat(reporte.hasta()).isEqualTo(dia);
    }

    @Test
    void debeDevolverElReporteEnCeroCuandoNoHayMermasEnElRango() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);
        when(mermaRepositorio.agruparPorInsumoYMotivo(desde, hasta)).thenReturn(List.of());

        ReporteMermas reporte = mermaServicio.reportar(desde, hasta);

        assertThat(reporte.costoTotal()).isEqualByComparingTo("0.00");
        assertThat(reporte.costoTotal().scale()).isEqualTo(2);
        assertThat(reporte.filas()).isEmpty();
        assertThat(reporte.porMotivo()).isEmpty();
    }

    @Test
    void debeResumirLasMermasDelMesEnCurso() {
        YearMonth mes = YearMonth.now();
        when(mermaRepositorio.totalEntreFechas(mes.atDay(1), mes.atEndOfMonth()))
                .thenReturn(new TotalMermas(new BigDecimal("125.40"), 8L));

        ResumenMermasMes resumen = mermaServicio.resumirMesActual();

        assertThat(resumen.anio()).isEqualTo(mes.getYear());
        assertThat(resumen.mes()).isEqualTo(mes.getMonthValue());
        assertThat(resumen.costoTotal()).isEqualByComparingTo("125.40");
        assertThat(resumen.cantidadMermas()).isEqualTo(8L);
    }

    @Test
    void debeResumirElMesEnCursoConCeroCuandoNoHayMermas() {
        YearMonth mes = YearMonth.now();
        when(mermaRepositorio.totalEntreFechas(mes.atDay(1), mes.atEndOfMonth()))
                .thenReturn(new TotalMermas(null, 0L));

        ResumenMermasMes resumen = mermaServicio.resumirMesActual();

        assertThat(resumen.costoTotal()).isEqualByComparingTo("0.00");
        assertThat(resumen.costoTotal().scale()).isEqualTo(2);
        assertThat(resumen.cantidadMermas()).isZero();
    }

    private Usuario cocineroDePrueba() {
        return new Usuario("Cocinero", "cocina@mermacero.pe", "hash-de-prueba", new Rol("COCINERO"));
    }

    private Insumo insumoDePrueba(String nombre, String stockActual) {
        Insumo insumo = new Insumo(nombre, UnidadMedida.KG, "Varios", BigDecimal.ONE);
        insumo.setStockActual(new BigDecimal(stockActual));
        return insumo;
    }

    private Lote loteDePrueba(Insumo insumo, String cantidad, String costoUnitario, int diasParaVencer) {
        Lote lote = new Lote(insumo, new BigDecimal(cantidad), new BigDecimal(costoUnitario), LocalDate.now().plusDays(diasParaVencer));
        ReflectionTestUtils.setField(lote, "id", 1L);
        return lote;
    }
}
