package src.raiz.ast;

import src.raiz.erros.BugCompilador;
import src.raiz.semantica.SimboloVariavel;
import src.raiz.tipos.Tipo;
import src.raiz.token.Token;

// Uma variável declarada explicitamente no código. Tem tipo e nome; se é um vetor, e de que tamanho, faz parte do tipo
public class Variavel extends NoSintatico {

    private final TipoNo tipo;
    private final String nome;

    // Preenchido pelo analisador Semântico
    private SimboloVariavel simbolo;

    public Variavel(TipoNo tipo, Token token) {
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

    // A variável como aparece depois do tipo base numa declaração: "v[10]"
    public String declaracaoSemTipo() {
        return nome + TipoVetorNo.dimensoes(tipo);
    }

    public void setSimbolo(SimboloVariavel simbolo) {
        this.simbolo = simbolo;
    }

    public SimboloVariavel getSimbolo() {
        if (simbolo == null) {
            throw new BugCompilador("Variável '" + nome + "' não resolvido pela análise semântica");
        }
        return simbolo;
    }

    @Override
    public String toString() {
        return "Variavel { tipo: " + tipo + ", nome: " + nome + " }";
    }

    @Override
    public String codigoOriginal() {
        return TipoVetorNo.base(tipo).codigoOriginal() + " " + declaracaoSemTipo();
    }

    @Override
    public String representacaoArvore(int profundidade) {
        return this.toString();
    }
}
