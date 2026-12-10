package src.raiz.ast;

import src.raiz.tipos.TipoPrimitivo;
import src.raiz.token.Token;

// Um tipo primitivo escrito pela sua palavra reservada: int, flut, car ou vazio
public final class TipoPrimitivoNo extends TipoNo {

    private final TipoPrimitivo tipo;

    public TipoPrimitivoNo(Token token, TipoPrimitivo tipo) {
        super(token);
        this.tipo = tipo;
    }

    @Override
    public TipoPrimitivo getTipo() {
        return tipo;
    }

    @Override
    public String codigoOriginal() {
        return tipo.getLexema();
    }

    @Override
    public String toString() {
        return tipo.name();
    }
}
