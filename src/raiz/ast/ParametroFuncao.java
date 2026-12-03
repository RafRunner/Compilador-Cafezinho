package src.raiz.ast;

import src.raiz.erros.BugCompilador;
import src.raiz.semantica.SimboloVariavel;
import src.raiz.tipos.Tipo;
import src.raiz.token.Token;

// Nó que representa um parâmetro de uma declaração de função.
// Os parâmetros serão transformados em variáveis dentro do escopo da função
public class ParametroFuncao extends NoSintatico {

    private final TipoNo tipo;
    private final String nome;

    // Preenchido pelo analisador Semântico
    private SimboloVariavel simbolo;

    public ParametroFuncao(Token token, TipoNo tipo) {
        super(token);
        this.tipo = tipo;
        this.nome = token.lexema();
    }

    public Tipo getTipo() {
        return tipo.getTipo();
    }

    public TipoNo getTipoNo() {
        return tipo;
    }

    public String getNome() {
        return nome;
    }

    public void setSimbolo(SimboloVariavel simbolo) {
        this.simbolo = simbolo;
    }

    public SimboloVariavel getSimbolo() {
        if (simbolo == null) {
            throw new BugCompilador("Parâmetro '" + nome + "' não resolvido pela análise semântica");
        }
        return simbolo;
    }

    @Override
    public String codigoOriginal() {
        return TipoVetorNo.base(tipo).codigoOriginal() + " " + nome + TipoVetorNo.dimensoes(tipo);
    }

    @Override
    public String toString() {
        return "ParametroFuncao { " +
                "tipo: " + tipo +
                ", nome: '" + nome + '\'' +
                " }";
    }

    @Override
    public String representacaoArvore(int profundidade) {
        return toString();
    }
}
