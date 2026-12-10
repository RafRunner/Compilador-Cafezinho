package src.raiz.ast.comandos;

import java.util.Set;

import src.raiz.ast.expressoes.ExpressaoIdentificador;
import src.raiz.tipos.Tipo;
import src.raiz.tipos.TipoPrimitivo;
import src.raiz.token.Token;

public final class ComandoLeia extends Comando {

    private static final Set<Tipo> TIPOS_SUPORTADOS = Set.of(
            TipoPrimitivo.CARACTERE, TipoPrimitivo.INTEIRO, TipoPrimitivo.FLUTUANTE
    );

    private final ExpressaoIdentificador expressaoIdentificador;

    public ComandoLeia(Token token, ExpressaoIdentificador expressaoIdentificador) {
        super(token);
        this.expressaoIdentificador = expressaoIdentificador;
    }

    public ExpressaoIdentificador getExpressaoIdentificador() {
        return expressaoIdentificador;
    }

    @Override
    public String codigoOriginal() {
        return "leia " + expressaoIdentificador.codigoOriginal() + ";";
    }

    @Override
    public String representacaoArvore(int profundidade) {
        return "ComandoLeia {\n"
                + getIndentacao(profundidade) + expressaoIdentificador.representacaoArvore(profundidade + 1) + "\n"
                + getIndentacao(profundidade - 1) + "}";
    }

    public static boolean isTipoSuportado(Tipo tipo) {
        return TIPOS_SUPORTADOS.contains(tipo);
    }
}
