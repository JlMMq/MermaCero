package edu.upc.sistemas.mermacero.modelo;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "consumo_lote")
public class ConsumoLote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "venta_detalle_id", nullable = false)
    private VentaDetalle ventaDetalle;

    @ManyToOne(optional = false)
    @JoinColumn(name = "lote_id", nullable = false)
    private Lote lote;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidad;

    protected ConsumoLote() {
    }

    public ConsumoLote(Lote lote, BigDecimal cantidad) {
        this.lote = lote;
        this.cantidad = cantidad;
    }

    public Long getId() { return id; }
    public VentaDetalle getVentaDetalle() { return ventaDetalle; }
    public void setVentaDetalle(VentaDetalle ventaDetalle) { this.ventaDetalle = ventaDetalle; }
    public Lote getLote() { return lote; }
    public void setLote(Lote lote) { this.lote = lote; }
    public BigDecimal getCantidad() { return cantidad; }
    public void setCantidad(BigDecimal cantidad) { this.cantidad = cantidad; }
}
