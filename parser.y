%language "Java"
%define api.package {src.raiz.generated}
%define api.parser.class {Parser}
%define api.parser.public
// Os valores ficam na pilha como Object, e o cast para os tipos genéricos (List<Variavel>...) não é verificável
%define api.parser.annotations {@SuppressWarnings("unchecked")}
%define api.value.type {Object}
%define parse.error custom
%define parse.lac full
%define parse.trace

%code imports {
    import java.util.*;
    import src.raiz.token.*;
    import src.raiz.ast.*;
    import src.raiz.ast.comandos.*;
    import src.raiz.ast.expressoes.*;
    import src.raiz.ast.declaracoes.*;
    import src.raiz.tipos.TipoPrimitivo;
}

// Terminais, com os mesmos nomes do enum TipoToken. O número de cada um sai daqui para o TabelasGramatica
%token <Token> PROGRAMA CAR INT FLUT VAZIO RETORNE LEIA ESCREVA NOVALINHA SE ENTAO SENAO
%token <Token> ENQUANTO EXECUTE PARA CONTINUE PARE COMO
%token <Token> OU E IGUAL DIFERENTE MENOR MAIOR MENOR_IGUAL MAIOR_IGUAL NEGACAO TERNARIO
%token <Token> MAIS MENOS VEZES DIVISAO RESTO
%token <Token> ATRIBUICAO VIRGULA PONTO_E_VIRGULA DOIS_PONTOS ABRE_CHAVE FECHA_CHAVE ABRE_PARENTESES
%token <Token> FECHA_PARENTESES ABRE_COLCHETE FECHA_COLCHETE
%token <Token> STRING_LITERAL CARACTERE_LITERAL IDENTIFICADOR INT_LITERAL FLUT_LITERAL

// Não terminais. O tipo é o do valor que a regra monta no $$; com ele o Bison já entrega cada $n convertido
%type <DeclaracaoFuncoesEVariaveis> DeclFuncVar
%type <BlocoPrograma> DeclProg
%type <List<Declarador>> DeclVar
%type <List<ParametroFuncao>> ListaParametrosCont
%type <ParametrosECorpo> DeclFunc
%type <List<ParametroFuncao>> ListaParametros
%type <BlocoDeclaracoes> Bloco
%type <DeclaracaoVariavelEmBloco> ListaDeclVar
%type <TipoNo> Tipo
%type <List<Comando>> ListaComando
%type <Comando> Comando
%type <ExpressaoIdentificador> LValueExpr
%type <Expressao> Expr AssignExpr CondExpr OrExpr AndExpr EqExpr DesigExpr AddExpr MulExpr ConvExpr UnExpr PrimExpr MaybeExpr
%type <List<Expressao>> ListExpr
%type <List<ExpressaoIdentificador>> ListLValueExpr

// Em diversas regras, criamos uma lista de valores e adicionamos no início dessa lista,
// isso é feito porque o analisador muitas vezes reduz regras correspondentes a partes
// posteriores do código primeiro. Se adicionássemos no final, a ordem ficaria invertida

// Em cada regra, é possível obter os valores dos não terminais (sempre Nós Sintáticos)
// ou terminais (sempre Tokens) usando $<posição na regra>. Também atribuímos um valor a
// uma regra (não terminal) com $$ = <Nó gerado pela regra>

// Definindo precedência na regra de derivação do se entao senao, para que um senao sempre se
// refira ao se mais próximo, sem ambiguidade ou decisão implícita
%precedence ENTAO
%precedence SENAO

%code {
private Programa programa = null;

// O que vem depois do nome numa declaração de função. O tipo e o nome ficam na regra de fora, que monta a DeclaracaoFuncao
private record ParametrosECorpo(List<ParametroFuncao> parametros, BlocoDeclaracoes corpo) {}

// Uma variável de uma declaração, antes de sabermos o tipo base. Com o tamanho, ela é um vetor desse tipo
private record Declarador(Token nome, Integer tamanhoVetor) {
    TipoNo tipo(TipoNo base) {
        return tamanhoVetor == null ? base : new TipoVetorNo(base, tamanhoVetor);
    }
}

public Programa getPrograma() {
    return programa;
}

public static Set<TipoToken> tokensEsperados(Context ctx) {
    SymbolKind[] esperados = new SymbolKind[Context.NTOKENS];
    int quantidade = ctx.getExpectedTokens(esperados, esperados.length);
    Set<TipoToken> tiposEsperados = EnumSet.noneOf(TipoToken.class);
    for (int i = 0; i < quantidade; i++) {
        SymbolKind simbolo = esperados[i];
        if (simbolo == SymbolKind.S_YYEOF) {
            tiposEsperados.add(TipoToken.EOF);
        } else {
            tiposEsperados.add(TipoToken.valueOf(simbolo.getName()));
        }
    }
    return tiposEsperados;
}

private DeclaracaoDeVariavel montaDeclaracao(TipoNo base, List<Declarador> declaradores) {
    List<Variavel> variaveis = declaradores.stream()
        .map(d -> new Variavel(d.tipo(base), d.nome()))
        .toList();

    return new DeclaracaoDeVariavel(base, variaveis);
}

// As declarações de um bloco, com a nova no início. O token da lista passa a ser o da primeira declaração
private DeclaracaoVariavelEmBloco adicionaDeclaracao(DeclaracaoDeVariavel declaracao, DeclaracaoVariavelEmBloco outras) {
    List<DeclaracaoDeVariavel> declaracoes = outras.getDeclaracoesDeVariaveis();
    declaracoes.addFirst(declaracao);
    return new DeclaracaoVariavelEmBloco(declaracao.getToken(), declaracoes);
}

private Integer tokenParaInt(Token token) {
    return Integer.parseInt(token.lexema());
}

private ComandoBloco blocoSemVariaveis(Token token, Comando... comandos) {
    return new ComandoBloco(token, new BlocoDeclaracoes(token, new DeclaracaoVariavelEmBloco(), List.of(comandos)));
}

private Comando comandoOuBloco(Token token, List<? extends Comando> comandos) {
    if (comandos.size() == 1) {
        return comandos.getFirst();
    }
    return blocoSemVariaveis(token, comandos.toArray(new Comando[0]));
}
}

%%

Programa:
      DeclFuncVar DeclProg {
        // Última regra a ser derivada. Termina de montar o programa.
        programa = new Programa($1, $2);
    }
    ;

DeclFuncVar:
      %empty {
        $$ = new DeclaracaoFuncoesEVariaveis();
    }
    | Tipo IDENTIFICADOR DeclVar PONTO_E_VIRGULA DeclFuncVar {
        List<Declarador> declaradores = $3;
        declaradores.addFirst(new Declarador($2, null));

        DeclaracaoFuncoesEVariaveis outrasDeclaracoes = $5;
        outrasDeclaracoes.getDeclaracoesDeVariaveis().addFirst(montaDeclaracao($1, declaradores));

        $$ = outrasDeclaracoes;
    }
    | Tipo IDENTIFICADOR ABRE_COLCHETE INT_LITERAL FECHA_COLCHETE DeclVar PONTO_E_VIRGULA DeclFuncVar {
        List<Declarador> declaradores = $6;
        declaradores.addFirst(new Declarador($2, tokenParaInt($4)));

        DeclaracaoFuncoesEVariaveis outrasDeclaracoes = $8;
        outrasDeclaracoes.getDeclaracoesDeVariaveis().addFirst(montaDeclaracao($1, declaradores));

        $$ = outrasDeclaracoes;
    }
    | Tipo IDENTIFICADOR DeclFunc DeclFuncVar {
        DeclaracaoFuncao declaracaoFuncao = new DeclaracaoFuncao($2, $1, $3.corpo(), $3.parametros());

        DeclaracaoFuncoesEVariaveis outrasDeclaracoes = $4;
        outrasDeclaracoes.getDeclaracoesDeFuncoes().addFirst(declaracaoFuncao);

        $$ = outrasDeclaracoes;
    }
    ;

DeclProg:
      PROGRAMA Bloco {
        $$ = new BlocoPrograma($1, $2);
    }
    ;

DeclVar:
      %empty {
        $$ = new LinkedList<>();
    }
    | VIRGULA IDENTIFICADOR DeclVar {
        Token identificador = $2;
        List<Declarador> declaradores = $3;

        Declarador declarador = new Declarador(identificador, null);
        declaradores.addFirst(declarador);

        $$ = declaradores;
    }
    | VIRGULA IDENTIFICADOR ABRE_COLCHETE INT_LITERAL FECHA_COLCHETE DeclVar {
        Token identificador = $2;
        Integer tamanhoVetor = tokenParaInt($4);
        List<Declarador> declaradores = $6;

        Declarador declarador = new Declarador(identificador, tamanhoVetor);
        declaradores.addFirst(declarador);

        $$ = declaradores;
    }
    ;

DeclFunc:
      ABRE_PARENTESES ListaParametros FECHA_PARENTESES Bloco {
        $$ = new ParametrosECorpo($2, $4);
    }
    ;

ListaParametros:
      %empty {
        $$ = new LinkedList<>();
    }
    | ListaParametrosCont
    ;

ListaParametrosCont:
      Tipo IDENTIFICADOR {
        List<ParametroFuncao> parametros = new LinkedList<>();
        parametros.add(new ParametroFuncao($2, $1));
        $$ = parametros;
    }
    | Tipo IDENTIFICADOR ABRE_COLCHETE FECHA_COLCHETE {
        List<ParametroFuncao> parametros = new LinkedList<>();
        parametros.add(new ParametroFuncao($2, new TipoVetorNo($1, null)));
        $$ = parametros;
    }
    | Tipo IDENTIFICADOR VIRGULA ListaParametrosCont {
        List<ParametroFuncao> parametros = $4;
        parametros.addFirst(new ParametroFuncao($2, $1));
        $$ = parametros;
    }
    | Tipo IDENTIFICADOR ABRE_COLCHETE FECHA_COLCHETE VIRGULA ListaParametrosCont {
        List<ParametroFuncao> parametros = $6;
        parametros.addFirst(new ParametroFuncao($2, new TipoVetorNo($1, null)));
        $$ = parametros;
    }
    ;

Bloco:
      ABRE_CHAVE ListaDeclVar ListaComando FECHA_CHAVE {
        $$ = new BlocoDeclaracoes($1, $2, $3);
    }
    | ABRE_CHAVE ListaDeclVar FECHA_CHAVE {
        $$ = new BlocoDeclaracoes($1, $2, List.of());
    }
    ;

ListaDeclVar:
      %empty {
        $$ = new DeclaracaoVariavelEmBloco();
    }
    | Tipo IDENTIFICADOR DeclVar PONTO_E_VIRGULA ListaDeclVar {
        List<Declarador> declaradores = $3;
        declaradores.addFirst(new Declarador($2, null));

        $$ = adicionaDeclaracao(montaDeclaracao($1, declaradores), $5);
    }
    | Tipo IDENTIFICADOR ABRE_COLCHETE INT_LITERAL FECHA_COLCHETE DeclVar PONTO_E_VIRGULA ListaDeclVar {
        List<Declarador> declaradores = $6;
        declaradores.addFirst(new Declarador($2, tokenParaInt($4)));

        $$ = adicionaDeclaracao(montaDeclaracao($1, declaradores), $8);
    }
    ;

Tipo:
      INT { $$ = new TipoPrimitivoNo($1, TipoPrimitivo.INTEIRO); }
    | FLUT { $$ = new TipoPrimitivoNo($1, TipoPrimitivo.FLUTUANTE); }
    | CAR { $$ = new TipoPrimitivoNo($1, TipoPrimitivo.CARACTERE); }
    | VAZIO { $$ = new TipoPrimitivoNo($1, TipoPrimitivo.VAZIO); }
    ;

ListaComando:
      Comando {
        List<Comando> comandos = new LinkedList<>();
        comandos.addFirst($1);
        $$ = comandos;
    }
    | Comando ListaComando  {
        List<Comando> comandos = $2;
        comandos.addFirst($1);
        $$ = comandos;
    }
    ;

Comando:
      PONTO_E_VIRGULA {
        $$ = new ComandoVazio($1);
    }
    | Expr PONTO_E_VIRGULA {
        Expressao expressao = $1;
        $$ = new ComandoComExpressao(expressao);
    }
    | RETORNE PONTO_E_VIRGULA {
        $$ = new ComandoRetorno($1, new ExpressaoVazio());
    }
    | RETORNE Expr PONTO_E_VIRGULA {
        Expressao expressao = $2;
        $$ = new ComandoRetorno($1, expressao);
    }
    | LEIA ListLValueExpr PONTO_E_VIRGULA {
        $$ = comandoOuBloco($1, $2.stream().map(lvalue -> new ComandoLeia($1, lvalue)).toList());
    }
    | ESCREVA ListExpr PONTO_E_VIRGULA {
        $$ = comandoOuBloco($1, $2.stream().map(expr -> new ComandoEscreva($1, expr)).toList());
    }
    | NOVALINHA PONTO_E_VIRGULA {
        $$ = new ComandoNovalinha($1);
    }
    | CONTINUE PONTO_E_VIRGULA {
        $$ = new ComandoContinue($1);
    }
    | PARE PONTO_E_VIRGULA {
        $$ = new ComandoPare($1);
    }
    | SE ABRE_PARENTESES Expr FECHA_PARENTESES ENTAO Comando %prec ENTAO {
        $$ = new ComandoSe($1, $3, $6);
    }
    | SE ABRE_PARENTESES Expr FECHA_PARENTESES ENTAO Comando SENAO Comando {
        $$ = new ComandoSe($1, $3, $6, $8);
    }
    | ENQUANTO ABRE_PARENTESES Expr FECHA_PARENTESES EXECUTE Comando {
        $$ = new ComandoEnquanto($1, $3, $6);
    }
    | Bloco {
        BlocoDeclaracoes bloco = $1;
        $$ = new ComandoBloco(bloco.getToken(), bloco);
    }
    | PARA ABRE_PARENTESES MaybeExpr PONTO_E_VIRGULA MaybeExpr PONTO_E_VIRGULA MaybeExpr FECHA_PARENTESES EXECUTE Comando {
        Token para = $1;
        Expressao expressaoInicializacao = $3;
        Expressao expressaoCondicao = $5;
        ComandoComExpressao passo = new ComandoComExpressao($7);
        Comando corpo = $10;

        ComandoEnquanto enquanto = new ComandoEnquanto(para, expressaoCondicao, corpo, passo);

        ComandoBloco blocoFor = blocoSemVariaveis(
            para,
            new ComandoComExpressao(expressaoInicializacao),
            enquanto
        );

        $$ = blocoFor;
    }
    ;

MaybeExpr:
      %empty {
        $$ = new ExpressaoVazio();
    }
    | Expr
    ;

Expr:
      AssignExpr
    ;

AssignExpr:
      CondExpr
    | LValueExpr ATRIBUICAO AssignExpr {
        ExpressaoIdentificador identificador = $1;
        $$ = new ExpressaoAtribuicao($2, identificador, $3);
    }
    ;

CondExpr:
      OrExpr
    | OrExpr TERNARIO Expr DOIS_PONTOS CondExpr {
        $$ = new ExpressaoTernaria($2, $1, $3, $5);
    }
    ;

OrExpr:
      AndExpr
    | OrExpr OU AndExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.OU, $1, $3);
    }
    ;

AndExpr:
      EqExpr
    | AndExpr E EqExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.E, $1, $3);
    }
    ;

EqExpr:
      DesigExpr
    | DesigExpr IGUAL DesigExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.IGUAL, $1, $3);
    }
    | DesigExpr DIFERENTE DesigExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.DIFERENTE, $1, $3);
    }
    ;

DesigExpr:
      AddExpr
    | AddExpr MENOR AddExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.MENOR, $1, $3);
    }
    | AddExpr MAIOR AddExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.MAIOR, $1, $3);
    }
    | AddExpr MAIOR_IGUAL AddExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.MAIOR_IGUAL, $1, $3);
    }
    | AddExpr MENOR_IGUAL AddExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.MENOR_IGUAL, $1, $3);
    }
    ;

AddExpr:
      MulExpr
    | AddExpr MAIS MulExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.SOMA, $1, $3);
    }
    | AddExpr MENOS MulExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.SUBTRACAO, $1, $3);
    }
    ;

MulExpr:
      ConvExpr
    | MulExpr VEZES ConvExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.MULTIPLICACAO, $1, $3);
    }
    | MulExpr DIVISAO ConvExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.DIVISAO, $1, $3);
    }
    | MulExpr RESTO ConvExpr {
        $$ = new ExpressaoBinaria($2, OperadorBinario.RESTO, $1, $3);
    }
    ;

ConvExpr:
      UnExpr
    | ConvExpr COMO Tipo {
        $$ = new ExpressaoConversao($2, $1, $3);
    }
    ;

UnExpr:
      PrimExpr
    | MENOS PrimExpr {
        $$ = new ExpressaoUnaria($1, OperadorUnario.NEGATIVO, $2);
    }
    | NEGACAO PrimExpr {
        $$ = new ExpressaoUnaria($1, OperadorUnario.NEGACAO, $2);
    }
    ;

LValueExpr:
      IDENTIFICADOR {
        $$ = new ExpressaoIdentificador($1, null);
    }
    | IDENTIFICADOR ABRE_COLCHETE Expr FECHA_COLCHETE {
        $$ = new ExpressaoIdentificador($1, $3);
    }
    ;

PrimExpr:
      IDENTIFICADOR ABRE_PARENTESES ListExpr FECHA_PARENTESES {
        $$ = new ExpressaoChamadaFuncao($1, $3);
    }
    | IDENTIFICADOR ABRE_PARENTESES FECHA_PARENTESES {
        $$ = new ExpressaoChamadaFuncao($1, new LinkedList<>());
    }
    | IDENTIFICADOR ABRE_COLCHETE Expr FECHA_COLCHETE {
        $$ = new ExpressaoIdentificador($1, $3);
    }
    | IDENTIFICADOR {
        $$ = new ExpressaoIdentificador($1, null);
    }
    | STRING_LITERAL {
        $$ = new ExpressaoStringLiteral($1);
    }
    | CARACTERE_LITERAL {
        $$ = new ExpressaoCaractereLiteral($1);
    }
    | INT_LITERAL {
        $$ = new ExpressaoInteiroLiteral($1);
    }
    | FLUT_LITERAL {
        $$ = new ExpressaoFlutuanteLiteral($1);
    }
    | ABRE_PARENTESES Expr FECHA_PARENTESES {
        Expressao expressao = $2;
        expressao.setEmParenteses(true);
        $$ = expressao;
    }
    ;

ListExpr:
      AssignExpr {
        List<Expressao> argumentos = new LinkedList<>();
        argumentos.add($1);
        $$ = argumentos;
    }
    | ListExpr VIRGULA AssignExpr {
        $1.add($3);
        $$ = $1;
    }
    ;

ListLValueExpr:
      LValueExpr {
        List<ExpressaoIdentificador> lvalues = new LinkedList<>();
        lvalues.add($1);
        $$ = lvalues;
    }
    | ListLValueExpr VIRGULA LValueExpr {
        $1.add($3);
        $$ = $1;
    }
    ;

%%
