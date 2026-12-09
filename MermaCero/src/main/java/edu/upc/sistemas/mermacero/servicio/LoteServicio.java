package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.repositorio.LoteRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class LoteServicio {

    private final LoteRepositorio loteRepositorio;

    public LoteServicio(LoteRepositorio loteRepositorio) {
        this.loteRepositorio = loteRepositorio;
    }

    @Transactional(readOnly = true)
    public List<Lote> listarConStockPorInsumo(Long insumoId) {
        return loteRepositorio.findConStockPorInsumo(insumoId);
    }

    @Transactional(readOnly = true)
    public List<Lote> listarPorVencer(int dias) {
        if (dias < 0) {
            throw new SolicitudInvalidaException("El número de días no puede ser negativo.");
        }
        return loteRepositorio.findPorVencer(LocalDate.now().plusDays(dias));
    }
}
