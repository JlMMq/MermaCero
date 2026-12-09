package edu.upc.sistemas.mermacero.excepcion;

public class ReglaNegocioException extends IllegalArgumentException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
