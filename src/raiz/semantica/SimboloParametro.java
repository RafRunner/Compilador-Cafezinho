package src.raiz.semantica;

import src.raiz.ast.ParametroFuncao;
import src.raiz.tipos.Tipo;
import src.raiz.token.Token;

public record SimboloParametro(ParametroFuncao parametro) implements SimboloVariavel {

    @Override
    public String getNome() {
        return parametro.getNome();
    }

    @Override
    public String getDescricao() {
        return "parâmetro de função";
    }

    @Override
    public String artigo() {
        return "o";
    }

    @Override
    public Token getToken() {
        return parametro.getToken();
    }

    @Override
    public Tipo getTipo() {
        return parametro.getTipo();
    }

    @Override
    public ParametroFuncao getDeclaracao() {
        return parametro;
    }
}
