package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.mermacero.excepcion.SolicitudInvalidaException;
import edu.upc.sistemas.mermacero.excepcion.StockInsuficienteException;
import edu.upc.sistemas.mermacero.modelo.Insumo;
import edu.upc.sistemas.mermacero.modelo.Lote;
import edu.upc.sistemas.mermacero.modelo.Merma;
import edu.upc.sistemas.mermacero.modelo.MotivoMerma;
import edu.upc.sistemas.mermacero.modelo.Usuario;
import edu.upc.sistemas.mermacero.repositorio.LoteRepositorio;
import edu.upc.sistemas.mermacero.repositorio.MermaAgrupada;
import edu.upc.sistemas.mermacero.repositorio.MermaRepositorio;
import edu.upc.sistemas.mermacero.repositorio.TotalMermas;
import edu.upc.sistemas.mermacero.repositorio.UsuarioRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class MermaServicio {

    private static final BigDecimal CERO = new BigDecimal("0.00");

    private final MermaRepositorio mermaRepositorio;
    private final LoteRepositorio loteRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;

    public MermaServicio(MermaRepositorio mermaRepositorio, LoteRepositorio loteRepositorio,
                         UsuarioRepositorio usuarioRepositorio) {
        this.mermaRepositorio = mermaRepositorio;
        this.loteRepositorio = loteRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
    }

    @Transactional
    public Merma registrar(Long loteId, BigDecimal cantidad, MotivoMerma motivo, String emailUsuario) {
        Lote lote = buscarLote(loteId);
        Usuario usuario = buscarUsuario(emailUsuario);
        Insumo insumo = lote.getInsumo();
        validarStock(lote, insumo, cantidad);
        BigDecimal costo = cantidad.multiply(lote.getCostoUnitario()).setScale(2, RoundingMode.HALF_UP);
        lote.setCantidadDisponible(lote.getCantidadDisponible().subtract(cantidad));
        insumo.setStockActual(insumo.getStockActual().subtract(cantidad));
        return mermaRepositorio.save(new Merma(insumo, lote, cantidad, motivo, costo, LocalDate.now(), usuario));
    }

    @Transactional(readOnly = true)
    public List<Merma> listarPorFecha(LocalDate fecha) {
        return mermaRepositorio.findByFechaOrderByIdDesc(fecha != null ? fecha : LocalDate.now());
    }

    @Transactional(readOnly = true)
    public ReporteMermas reportar(LocalDate desde, LocalDate hasta) {
        validarFechas(desde, hasta);
        List<MermaAgrupada> filas = mermaRepositorio.agruparPorInsumoYMotivo(desde, hasta);
        BigDecimal costoTotal = filas.stream()
                .map(MermaAgrupada::costo)
                .reduce(CERO, BigDecimal::add);
        return new ReporteMermas(desde, hasta, costoTotal, filas, agruparPorMotivo(filas));
    }

    @Transactional(readOnly = true)
    public ResumenMermasMes resumirMesActual() {
        YearMonth mes = YearMonth.now();
        TotalMermas total = mermaRepositorio.totalEntreFechas(mes.atDay(1), mes.atEndOfMonth());
        BigDecimal costo = total.costo() != null ? total.costo() : CERO;
        return new ResumenMermasMes(mes.getYear(), mes.getMonthValue(), costo, total.cantidad());
    }

    private void validarFechas(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new SolicitudInvalidaException("La fecha inicial no puede ser mayor que la final.");
        }
    }

    private List<CostoMotivo> agruparPorMotivo(List<MermaAgrupada> filas) {
        Map<MotivoMerma, BigDecimal> costos = new EnumMap<>(MotivoMerma.class);
        filas.forEach(fila -> costos.merge(fila.motivo(), fila.costo(), BigDecimal::add));
        return costos.entrySet().stream()
                .map(entrada -> new CostoMotivo(entrada.getKey(), entrada.getValue()))
                .sorted(Comparator.comparing(CostoMotivo::costo).reversed())
                .toList();
    }

    private Lote buscarLote(Long id) {
        return loteRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un lote con el ID " + id + "."));
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepositorio.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un usuario con el email " + email + "."));
    }

    private void validarStock(Lote lote, Insumo insumo, BigDecimal cantidad) {
        if (cantidad.compareTo(lote.getCantidadDisponible()) > 0) {
            throw new StockInsuficienteException(
                    "Stock insuficiente en el lote " + lote.getId() + " de " + insumo.getNombre()
                            + ": se requieren " + formatear(cantidad) + " " + insumo.getUnidadMedida()
                            + " y solo hay " + formatear(lote.getCantidadDisponible()) + " "
                            + insumo.getUnidadMedida() + " disponibles.");
        }
    }

    private String formatear(BigDecimal cantidad) {
        return cantidad.setScale(3, RoundingMode.HALF_UP).toPlainString();
    }
}
