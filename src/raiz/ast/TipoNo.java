package src.raiz.ast;

import src.raiz.tipos.Tipo;
import src.raiz.token.Token;

// Um tipo como foi escrito no código. O Tipo que ele denota é o que importa para a análise e a geração de código;
// o nó guarda a posição no código e como reconstruí-lo.
// Hoje todo tipo é determinado só pela sintaxe. Quando houver tipos com nome (registros, classes), o Tipo de um nó
// passa a depender de uma tabela de tipos, e quem o resolve é o analisador semântico
public abstract sealed class TipoNo extends NoSintatico permits TipoPrimitivoNo, TipoVetorNo {

    protected TipoNo(Token token) {
        super(token);
    }

    public abstract Tipo getTipo();

    @Override
    public String representacaoArvore(int profundidade) {
        return toString();
    }
}
