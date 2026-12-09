package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.repositorio.LoteRepositorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoteServicioTest {

    @Mock
    private LoteRepositorio loteRepositorio;

    @InjectMocks
    private LoteServicio loteServicio;

    @Test
    void debeListarLosLotesConStockDelInsumo() {
        List<Lote> lotes = List.of();
        when(loteRepositorio.findConStockPorInsumo(3L)).thenReturn(lotes);

        List<Lote> resultado = loteServicio.listarConStockPorInsumo(3L);

        assertThat(resultado).isSameAs(lotes);
    }

    @Test
    void debeConsultarLosLotesQueVencenHastaHoyMasLosDiasIndicados() {
        List<Lote> lotes = List.of();
        when(loteRepositorio.findPorVencer(LocalDate.now().plusDays(7))).thenReturn(lotes);

        List<Lote> resultado = loteServicio.listarPorVencer(7);

        assertThat(resultado).isSameAs(lotes);
    }

    @Test
    void debeConsultarSoloLosLotesQueVencenHoyCuandoLosDiasSonCero() {
        List<Lote> lotes = List.of();
        when(loteRepositorio.findPorVencer(LocalDate.now())).thenReturn(lotes);

        List<Lote> resultado = loteServicio.listarPorVencer(0);

        assertThat(resultado).isSameAs(lotes);
    }

    @Test
    void debeRechazarLaConsultaCuandoLosDiasSonNegativos() {
        assertThatThrownBy(() -> loteServicio.listarPorVencer(-1))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("El número de días no puede ser negativo.");

        verify(loteRepositorio, never()).findPorVencer(any(LocalDate.class));
    }
}
