package edu.upc.sistemas.mermacero.excepcion;

public class RecursoDuplicadoException extends IllegalArgumentException {

    public RecursoDuplicadoException(String mensaje) {
        super(mensaje);
    }
}
