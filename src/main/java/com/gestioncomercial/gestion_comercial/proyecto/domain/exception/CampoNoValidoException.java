package com.gestioncomercial.gestion_comercial.proyecto.domain.exception;

// un campo concreto no es válido: la respuesta dice cuál, para que el formulario
// pinte el error debajo de ese campo. Hereda de IllegalArgumentException: sigue siendo un 400
public class CampoNoValidoException extends IllegalArgumentException {

    private final String campo;

    public CampoNoValidoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
