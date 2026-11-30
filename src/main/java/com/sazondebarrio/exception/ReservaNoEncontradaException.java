package com.sazondebarrio.exception;

/** Se lanza cuando se busca, edita o elimina una reserva que no existe. */
public class ReservaNoEncontradaException extends RuntimeException {

    public ReservaNoEncontradaException(Long id) {
        super("No existe la reserva N.º " + id + ".");
    }
}
