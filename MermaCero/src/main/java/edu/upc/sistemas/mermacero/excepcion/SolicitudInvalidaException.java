package edu.upc.sistemas.mermacero.excepcion;

public class SolicitudInvalidaException extends IllegalArgumentException {

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
