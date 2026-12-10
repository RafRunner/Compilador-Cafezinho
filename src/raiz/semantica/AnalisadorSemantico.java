package src.raiz.semantica;

import src.raiz.ast.ParametroFuncao;
import src.raiz.ast.Programa;
import src.raiz.ast.Variavel;
import src.raiz.ast.comandos.*;
import src.raiz.ast.declaracoes.*;
import src.raiz.ast.expressoes.*;
import src.raiz.erros.BugCompilador;
import src.raiz.erros.ErroSemantico;
import src.raiz.tipos.Tipo;
import src.raiz.tipos.TipoPrimitivo;
import src.raiz.tipos.TipoVetor;
import src.raiz.token.Token;

import java.util.List;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.UnaryOperator;

// Valida as regras da linguagem e anota a AST para a geração de código: toda expressão recebe seu tipo,
// todo identificador o símbolo da variável a que se refere e toda chamada a função chamada.
// Não sabe nada sobre a arquitetura alvo: depois dele, um backend só precisa ler as anotações
public class AnalisadorSemantico {

    private final TabelaDeSimbolos tabelaGlobal = new TabelaDeSimbolos();

    // Função sendo analisada. Null quando estamos no bloco programa
    private DeclaracaoFuncao funcaoAtual = null;
    private final Deque<ComandoEnquanto> lacosAtuais = new ArrayDeque<>();

    public void analisar(Programa programa) {
        lacosAtuais.clear();
        verificarEstrutura(programa);

        analisarDeclaracoesGlobais(programa.getDeclaracaoFuncoesEVariaveis());

        funcaoAtual = null;
        analisarBloco(programa.getBlocoPrograma().getBlocoDeclaracoes(), tabelaGlobal.criaBlocoInterno());
    }

    // Primeiro passe: regras que dependem só da forma do programa, não de nomes ou tipos. Os blocos são
    // verificados de dentro para fora, para que o erro reportado seja o mais específico
    private void verificarEstrutura(Programa programa) {
        for (DeclaracaoGlobal declaracao : programa.getDeclaracaoFuncoesEVariaveis().getDeclaracoesEmOrdem()) {
            switch (declaracao) {
                case DeclaracaoDeVariavel declaracaoDeVariavel ->
                    declaracaoDeVariavel.getVariaveis().forEach(this::validaDeclaracao);
                case DeclaracaoFuncao funcao -> verificarEstruturaFuncao(funcao);
            }
        }

        verificarEstruturaBloco(programa.getBlocoPrograma().getBlocoDeclaracoes());
    }

    private void verificarEstruturaFuncao(DeclaracaoFuncao funcao) {
        for (ParametroFuncao parametro : funcao.getParametros()) {
            if (contemVazio(parametro.getTipo())) {
                throw new ErroSemantico(
                        "Parâmetro '" + parametro.getNome() + "' não pode ter tipo vazio",
                        parametro.getToken()
                );
            }
        }

        verificarEstruturaBloco(funcao.getCorpo());

        if (!funcao.getTipoRetorno().isVazio() && !terminaComRetorno(funcao.getCorpo())) {
            throw new ErroSemantico(
                    "Função '" + funcao.getNome() + "' deve terminar com expressão de retorno",
                    funcao.getToken()
            );
        }
    }

    private void verificarEstruturaBloco(BlocoDeclaracoes bloco) {
        for (DeclaracaoDeVariavel declaracaoDeVariavel : bloco.getVariaveis().getDeclaracoesDeVariaveis()) {
            declaracaoDeVariavel.getVariaveis().forEach(this::validaDeclaracao);
        }

        List<Comando> comandos = bloco.getComandos();
        comandos.forEach(this::verificarEstruturaComando);

        for (int i = 0; i < comandos.size() - 1; i++) {
            if (terminaComDesvio(comandos.get(i))) {
                throw new ErroSemantico(
                        "Código inacessível. Comando de desvio deve ser o último do bloco", comandos.get(i).getToken()
                );
            }
        }
    }

    // Procura blocos aninhados nos comandos
    private void verificarEstruturaComando(Comando comando) {
        switch (comando) {
            case ComandoBloco comandoBloco -> verificarEstruturaBloco(comandoBloco.getDeclaracoes());
            case ComandoSe comandoSe -> {
                verificarEstruturaComando(comandoSe.getConsequencia());
                if (comandoSe.getAlternativa() != null) {
                    verificarEstruturaComando(comandoSe.getAlternativa());
                }
            }
            case ComandoEnquanto comandoEnquanto -> {
                lacosAtuais.push(comandoEnquanto);
                try {
                    verificarEstruturaComando(comandoEnquanto.getComando());
                } finally {
                    lacosAtuais.pop();
                }
            }
            case ComandoComExpressao ignored -> {
            }
            case ComandoEscreva ignored -> {
            }
            case ComandoLeia ignored -> {
            }
            case ComandoNovalinha ignored -> {
            }
            case ComandoContinue cont -> verificarEstruturaContinue(cont);
            case ComandoPare pare -> verificarEstruturaPare(pare);
            case ComandoRetorno ignored -> {
            }
            case ComandoVazio ignored -> {
            }
        }
    }

    private void verificarEstruturaContinue(ComandoContinue comando) {
        if (lacosAtuais.isEmpty()) {
            throw new ErroSemantico("Comando continue só pode ser usado dentro de um laço", comando.getToken());
        }
        comando.setEnquanto(lacosAtuais.peek());
    }

    private void verificarEstruturaPare(ComandoPare comando) {
        if (lacosAtuais.isEmpty()) {
            throw new ErroSemantico("Comando pare só pode ser usado dentro de um laço", comando.getToken());
        }
        comando.setEnquanto(lacosAtuais.peek());
    }

    private void validaDeclaracao(Variavel variavel) {
        Tipo tipo = variavel.getTipo();
        if (contemVazio(tipo)) {
            throw new ErroSemantico(
                    "Variável '" + variavel.getNome() + "' não pode ter tipo vazio", variavel.getToken()
            );
        }
        if (contemVetorTamanhoZero(tipo)) {
            throw new ErroSemantico("Vetor '" + variavel.getNome() + "' não pode ter tamanho 0", variavel.getToken());
        }
    }

    // vazio não é tipo de valor: não serve para variáveis e parâmetros, nem para os elementos de um vetor
    private static boolean contemVazio(Tipo tipo) {
        return switch (tipo) {
            case TipoPrimitivo primitivo -> primitivo.isVazio();
            case TipoVetor vetor -> contemVazio(vetor.elemento());
        };
    }

    private static boolean contemVetorTamanhoZero(Tipo tipo) {
        return tipo instanceof TipoVetor vetor
                && (Integer.valueOf(0).equals(vetor.tamanho()) || contemVetorTamanhoZero(vetor.elemento()));
    }

    private boolean terminaComDesvio(BlocoDeclaracoes bloco) {
        if (bloco.getComandos().isEmpty()) {
            return false;
        }

        return terminaComDesvio(bloco.getComandos().getLast());
    }

    private boolean terminaComDesvio(Comando comando) {
        return switch (comando) {
            case ComandoBloco bloco -> terminaComDesvio(bloco.getDeclaracoes());
            case ComandoSe comandoSe -> comandoSe.getAlternativa() != null
                    && terminaComDesvio(comandoSe.getConsequencia())
                    && terminaComDesvio(comandoSe.getAlternativa());
            case ComandoComExpressao ignored -> false;
            case ComandoEnquanto ignored -> false;
            case ComandoEscreva ignored -> false;
            case ComandoLeia ignored -> false;
            case ComandoNovalinha ignored -> false;
            case ComandoVazio ignored -> false;
            case ComandoContinue ignored -> true;
            case ComandoPare ignored -> true;
            case ComandoRetorno ignored -> true;
        };
    }

    private boolean terminaComRetorno(BlocoDeclaracoes bloco) {
        if (bloco.getComandos().isEmpty()) {
            return false;
        }

        return terminaComRetorno(bloco.getComandos().getLast());
    }

    private boolean terminaComRetorno(Comando comando) {
        return switch (comando) {
            case ComandoRetorno ignored -> true;
            case ComandoBloco comandoBloco -> terminaComRetorno(comandoBloco.getDeclaracoes());
            // Um 'se' só garante o retorno se tiver 'senao' e os dois caminhos retornarem
            case ComandoSe comandoSe -> comandoSe.getAlternativa() != null
                    && terminaComRetorno(comandoSe.getConsequencia())
                    && terminaComRetorno(comandoSe.getAlternativa());
            // Um laço pode não executar nenhuma vez, então não garante o retorno
            case ComandoEnquanto ignored -> false;
            case ComandoComExpressao ignored -> false;
            case ComandoEscreva ignored -> false;
            case ComandoLeia ignored -> false;
            case ComandoNovalinha ignored -> false;
            case ComandoContinue ignored -> false;
            case ComandoPare ignored -> false;
            case ComandoVazio ignored -> false;
        };
    }

    // Segundo passe: resolve nomes, verifica tipos e anota a AST.
    // Funções e variáveis globais são processadas na ordem em que aparecem: uma função só enxerga
    // as globais e funções declaradas antes dela (e ela mesma, permitindo recursão)
    private void analisarDeclaracoesGlobais(DeclaracaoFuncoesEVariaveis declaracoes) {
        for (DeclaracaoGlobal declaracao : declaracoes.getDeclaracoesEmOrdem()) {
            switch (declaracao) {
                case DeclaracaoDeVariavel declaracaoDeVariavel -> {
                    for (Variavel variavel : declaracaoDeVariavel.getVariaveis()) {
                        SimboloVariavel simboloVariavel = new SimboloVariavelGlobal(variavel);
                        tabelaGlobal.adicionaSimbolo(simboloVariavel);
                        variavel.setSimbolo(simboloVariavel);
                    }
                }
                case DeclaracaoFuncao funcao -> analisarFuncao(funcao);
            }
        }
    }

    private void analisarFuncao(DeclaracaoFuncao funcao) {
        // Os parâmetros ficam no mesmo escopo do corpo da função
        TabelaDeSimbolos tabelaFuncao = tabelaGlobal.criaBlocoInterno();
        tabelaGlobal.adicionaSimbolo(new SimboloFuncao(funcao));

        for (ParametroFuncao parametro : funcao.getParametros()) {
            SimboloVariavel simboloVariavel = new SimboloParametro(parametro);
            tabelaFuncao.adicionaSimbolo(simboloVariavel);
            parametro.setSimbolo(simboloVariavel);
        }

        funcaoAtual = funcao;
        analisarBloco(funcao.getCorpo(), tabelaFuncao);
    }

    private void analisarBloco(BlocoDeclaracoes bloco, TabelaDeSimbolos tabela) {
        for (DeclaracaoDeVariavel declaracaoDeVariavel : bloco.getVariaveis().getDeclaracoesDeVariaveis()) {
            for (Variavel variavel : declaracaoDeVariavel.getVariaveis()) {
                SimboloVariavel simboloVariavel = new SimboloVariavelLocal(variavel);
                tabela.adicionaSimbolo(simboloVariavel);
                variavel.setSimbolo(simboloVariavel);
            }
        }

        for (Comando comando : bloco.getComandos()) {
            analisarComando(comando, tabela);
        }
    }

    private void analisarComando(Comando comando, TabelaDeSimbolos tabela) {
        switch (comando) {
            case ComandoBloco comandoBloco -> analisarBloco(comandoBloco.getDeclaracoes(), tabela.criaBlocoInterno());
            case ComandoComExpressao comandoComExpressao ->
                analisarExpressao(comandoComExpressao.getExpressao(), tabela);
            case ComandoEscreva comandoEscreva -> {
                if (analisarExpressao(comandoEscreva.getExpressao(), tabela).isVazio()) {
                    throw new ErroSemantico("Não se pode escrever valor vazio", comandoEscreva.getToken());
                }
            }
            case ComandoLeia comandoLeia -> analisarLeia(comandoLeia, tabela);
            case ComandoNovalinha ignored -> {
            }
            case ComandoContinue ignored -> {
            }
            case ComandoPare ignored -> {
            }
            case ComandoVazio ignored -> {
            }
            case ComandoRetorno comandoRetorno -> analisarRetorno(comandoRetorno, tabela);
            case ComandoSe comandoSe -> {
                analisarCondicional(comandoSe.getSe(), tabela);
                analisarComando(comandoSe.getConsequencia(), tabela);
                if (comandoSe.getAlternativa() != null) {
                    analisarComando(comandoSe.getAlternativa(), tabela);
                }
            }
            case ComandoEnquanto comandoEnquanto -> {
                if (!(comandoEnquanto.getCondicional() instanceof ExpressaoVazio)) {
                    analisarCondicional(comandoEnquanto.getCondicional(), tabela);
                }

                analisarComando(comandoEnquanto.getComando(), tabela);

                if (comandoEnquanto.getPasso() != null) {
                    analisarComando(comandoEnquanto.getPasso(), tabela);
                }
            }
        }
    }

    private void analisarLeia(ComandoLeia comandoLeia, TabelaDeSimbolos tabela) {
        ExpressaoIdentificador alvo = comandoLeia.getExpressaoIdentificador();
        Simbolo simbolo = getSimbolo(alvo.getToken(), tabela, alvo.getIdentificador());

        // Ler um valor é atribuí-lo à variável, então as mesmas regras de atribuição se aplicam
        analisarAtribuicao(alvo, simbolo, comandoLeia.getToken(), tabela, tipo -> {
            if (!ComandoLeia.isTipoSuportado(tipo)) {
                throw new ErroSemantico("Tipo " + tipo + " não suportado para leitura", comandoLeia.getToken());
            }
            return tipo;
        });
    }

    private void analisarRetorno(ComandoRetorno comandoRetorno, TabelaDeSimbolos tabela) {
        Tipo tipoRetorno = analisarExpressao(comandoRetorno.getExpressao(), tabela);

        // No bloco programa, o valor retornado vira o código de saída e qualquer tipo é aceito
        if (funcaoAtual == null) {
            return;
        }

        Tipo tipoEsperado = funcaoAtual.getTipoRetorno();
        if (!tipoEsperado.aceita(tipoRetorno)) {
            String mensagem;
            if (tipoEsperado.isVazio()) {
                mensagem = "Não se pode retornar valor de função com retorno vazio na função '"
                        + funcaoAtual.getNome() + "'";
            } else {
                mensagem = "Tipo de retorno incompatível na função '" + funcaoAtual.getNome() + "' Esperado: "
                        + tipoEsperado + ", recebido: " + tipoRetorno;
            }
            throw new ErroSemantico(mensagem, comandoRetorno.getToken());
        }
    }

    // Analisa a expressão, anota seu tipo e o retorna
    private Tipo analisarExpressao(Expressao expressao, TabelaDeSimbolos tabela) {
        Tipo tipo = switch (expressao) {
            case ExpressaoIdentificador identificador -> analisarIdentificador(identificador, tabela);
            case ExpressaoInteiroLiteral ignored -> TipoPrimitivo.INTEIRO;
            case ExpressaoFlutuanteLiteral ignored -> TipoPrimitivo.FLUTUANTE;
            case ExpressaoCaractereLiteral ignored -> TipoPrimitivo.CARACTERE;
            case ExpressaoStringLiteral ignored -> TipoPrimitivo.STRING;
            case ExpressaoAtribuicao atribuicao -> {
                ExpressaoIdentificador alvo = atribuicao.getIdentificador();
                Simbolo simbolo = getSimbolo(atribuicao.getToken(), tabela, alvo.getIdentificador());
                yield analisarAtribuicao(
                        alvo, simbolo, atribuicao.getToken(), tabela,
                        ignored -> analisarExpressao(atribuicao.getExpressaoLadoDireito(), tabela)
                );
            }
            case ExpressaoBinaria binaria -> analisarBinaria(binaria, tabela);
            case ExpressaoUnaria unaria -> analisarUnaria(unaria, tabela);
            case ExpressaoTernaria ternaria -> analisarTernaria(ternaria, tabela);
            case ExpressaoChamadaFuncao chamada -> analisarChamada(chamada, tabela);
            case ExpressaoVazio ignored -> TipoPrimitivo.VAZIO;
            case ExpressaoConversao conversao -> analisarConversao(conversao, tabela);
        };

        expressao.setTipo(tipo);
        return tipo;
    }

    // Para expressões cujo valor é usado: uma chamada de função vazio não produz valor
    private Tipo analisarValor(Expressao expressao, TabelaDeSimbolos tabela) {
        Tipo tipo = analisarExpressao(expressao, tabela);
        if (tipo.isVazio()) {
            throw new ErroSemantico("Função de retorno vazio não pode ser usada aqui", expressao.getToken());
        }

        return tipo;
    }

    private void analisarCondicional(Expressao expressao, TabelaDeSimbolos tabela) {
        if (analisarExpressao(expressao, tabela) != TipoPrimitivo.INTEIRO) {
            throw new ErroSemantico("Condicional deve retornar tipo booleano (inteiro)", expressao.getToken());
        }
    }

    private Tipo analisarIdentificador(ExpressaoIdentificador identificador, TabelaDeSimbolos tabela) {
        String nome = identificador.getIdentificador();
        Simbolo simbolo = getSimbolo(identificador.getToken(), tabela, nome);

        if (!(simbolo instanceof SimboloVariavel variavel)) {
            throw new ErroSemantico("'" + nome + "' é uma função, deve ser invocada", identificador.getToken());
        }
        if (!variavel.isVetor() && identificador.getIndex() != null) {
            throw new ErroSemantico(
                    "Variável '" + nome + "' não é um vetor, não pode ser indexada", identificador.getToken()
            );
        }
        if (variavel.isVetor() && identificador.getIndex() == null) {
            throw new ErroSemantico(
                    "Vetor '" + nome + "' deve ser indexado, só pode ser usado sem índice como argumento de função",
                    identificador.getToken()
            );
        }

        if (variavel.isVetor()) {
            analisarIndex(identificador, tabela);
        }

        identificador.setSimbolo(variavel);
        return tipoAcessado(identificador, variavel);
    }

    // O tipo do que o identificador acessa: a própria variável ou, com índice, um elemento do vetor. As verificações
    // de que o índice só aparece em vetores, e de que vetores sempre têm índice, já foram feitas
    private static Tipo tipoAcessado(ExpressaoIdentificador identificador, SimboloVariavel variavel) {
        if (identificador.getIndex() == null) {
            return variavel.getTipo();
        }
        return ((TipoVetor) variavel.getTipo()).elemento();
    }

    private void analisarIndex(ExpressaoIdentificador identificador, TabelaDeSimbolos tabela) {
        if (analisarExpressao(identificador.getIndex(), tabela) != TipoPrimitivo.INTEIRO) {
            throw new ErroSemantico("Expressão de index deve ser um inteiro!", identificador.getToken());
        }
    }

    // Conversões só existem quando escritas com 'como'. Para o mesmo tipo não fazem nada; entre int e flut, de flut
    // para int trunca em direção a zero
    private Tipo analisarConversao(ExpressaoConversao conversao, TabelaDeSimbolos tabela) {
        Tipo origem = analisarExpressao(conversao.getExpressao(), tabela);
        Tipo destino = conversao.getDestino();

        boolean entreNumericos = origem.isNumerico() && destino.isNumerico();
        if (!origem.equals(destino) && !entreNumericos) {
            throw new ErroSemantico(
                    "Não é possível converter valor do tipo " + origem + " para " + destino, conversao.getToken()
            );
        }
        return destino;
    }

    // Usada pela atribuição e pelo comando leia. analisarValor recebe o tipo do alvo, analisa o valor atribuído e
    // retorna seu tipo
    private Tipo analisarAtribuicao(
            ExpressaoIdentificador alvo,
            Simbolo simbolo,
            Token token,
            TabelaDeSimbolos tabela,
            UnaryOperator<Tipo> analisarValor
    ) {
        String nome = alvo.getIdentificador();

        if (!(simbolo instanceof SimboloVariavel variavel)) {
            throw new ErroSemantico("'" + nome + "' é uma função, não pode ter valor atribuído", token);
        }
        if (!variavel.isVetor() && alvo.getIndex() != null) {
            throw new ErroSemantico("Variável '" + nome + "' não é um vetor, não pode ser indexada", token);
        }
        if (variavel.isVetor() && alvo.getIndex() == null) {
            throw new ErroSemantico("Vetor '" + nome + "' só pode receber atribuição com índice", token);
        }

        Tipo tipoAlvo = tipoAcessado(alvo, variavel);
        Tipo tipoValor = analisarValor.apply(tipoAlvo);
        if (!tipoAlvo.aceita(tipoValor)) {
            String mensagem = "A variável '" + nome + "' é do tipo " + tipoAlvo
                    + " e não pode receber valor do tipo " + tipoValor;
            throw new ErroSemantico(mensagem, token);
        }

        if (variavel.isVetor()) {
            analisarIndex(alvo, tabela);
        }

        alvo.setSimbolo(variavel);
        alvo.setTipo(tipoAlvo);
        return tipoValor;
    }

    private Tipo analisarBinaria(ExpressaoBinaria expressao, TabelaDeSimbolos tabela) {
        OperadorBinario operador = expressao.getOperador();
        String descricao = operador.getDescricao();

        // Os operandos lógicos são validados um a um, pois o direito pode nem ser avaliado (curto-circuito)
        if (operador.getCategoria() == OperadorBinario.Categoria.LOGICA) {
            exigeInteiro(expressao, analisarValor(expressao.getEsquerda(), tabela));
            exigeInteiro(expressao, analisarValor(expressao.getDireita(), tabela));
            return TipoPrimitivo.INTEIRO;
        }

        Tipo esquerdo = analisarValor(expressao.getEsquerda(), tabela);
        Tipo direito = analisarValor(expressao.getDireita(), tabela);

        return switch (operador.getCategoria()) {
            case ARITMETICA -> {
                if (!esquerdo.isNumerico() || !direito.isNumerico()) {
                    throw new ErroSemantico(
                            descricao + " só pode ser aplicado entre valores numéricos", expressao.getToken()
                    );
                }
                // Entre int e flut, o int é convertido e o resultado é flut
                yield esquerdo.isFlutuante() || direito.isFlutuante()
                        ? TipoPrimitivo.FLUTUANTE
                        : esquerdo;
            }
            case INTEIRA -> {
                exigeInteiro(expressao, esquerdo);
                exigeInteiro(expressao, direito);
                yield TipoPrimitivo.INTEIRO;
            }
            case COMPARACAO -> {
                if (!esquerdo.equals(direito)) {
                    throw new ErroSemantico(
                            "Só se pode realizar operação " + descricao + " com valores do mesmo tipo!",
                            expressao.getDireita().getToken()
                    );
                }
                yield TipoPrimitivo.INTEIRO;
            }
            case LOGICA -> throw new BugCompilador("Operador lógico já tratado");
        };
    }

    private void exigeInteiro(ExpressaoBinaria expressao, Tipo tipo) {
        if (tipo != TipoPrimitivo.INTEIRO) {
            throw new ErroSemantico(
                    expressao.getOperador().getDescricao() + " só pode ser aplicado entre inteiros",
                    expressao.getToken()
            );
        }
    }

    private Tipo analisarUnaria(ExpressaoUnaria expressao, TabelaDeSimbolos tabela) {
        Tipo tipo = analisarValor(expressao.getExpressao(), tabela);

        switch (expressao.getOperador()) {
            case NEGACAO -> {
                if (tipo != TipoPrimitivo.INTEIRO) {
                    throw new ErroSemantico(
                            "Não se pode aplicar negação a valores não booleanos (inteiros)", expressao.getToken()
                    );
                }
            }
            case NEGATIVO -> {
                if (!tipo.isNumerico()) {
                    throw new ErroSemantico(
                            "Não se pode aplicar negativo a valores não numéricos", expressao.getToken()
                    );
                }
            }
        }

        return tipo;
    }

    private Tipo analisarTernaria(ExpressaoTernaria expressao, TabelaDeSimbolos tabela) {
        analisarCondicional(expressao.getCondicao(), tabela);
        Tipo tipoSe = analisarValor(expressao.getSe(), tabela);
        Tipo tipoSenao = analisarValor(expressao.getSenao(), tabela);

        if (!tipoSe.equals(tipoSenao)) {
            throw new ErroSemantico(
                    "Os ramos da expressão ternária devem retornar o mesmo tipo.", expressao.getToken()
            );
        }

        return tipoSe;
    }

    private Tipo analisarChamada(ExpressaoChamadaFuncao chamada, TabelaDeSimbolos tabela) {
        String nome = chamada.getNomeFuncao();
        Simbolo simbolo = tabela.getSimbolo(nome);

        if (simbolo == null) {
            throw new ErroSemantico("A função '" + nome + "' não foi declarada", chamada.getToken());
        }

        Tipo tipoRetorno = switch (simbolo) {
            case SimboloFuncaoNativa nativa -> analisarChamadaNativa(chamada, nativa.funcao(), tabela);
            case SimboloFuncao funcao -> analisarChamadaFuncao(chamada, funcao.declaracao(), tabela);
            case SimboloVariavel ignored ->
                throw new ErroSemantico("'" + nome + "' não é uma função", chamada.getToken());
        };

        chamada.setFuncao((SimboloInvocavel) simbolo);
        return tipoRetorno;
    }

    private Tipo analisarChamadaNativa(
            ExpressaoChamadaFuncao chamada, FuncaoNativa funcao, TabelaDeSimbolos tabela
    ) {
        List<Expressao> argumentos = chamada.getArgumentos();
        if (funcao.parametros.size() != argumentos.size()) {
            String mensagem = String.format(
                    "Função nativa '%s' espera receber %d argumento(s), mas recebeu %d",
                    funcao.nome, funcao.parametros.size(), argumentos.size()
            );
            throw new ErroSemantico(mensagem, chamada.getToken());
        }

        for (int i = 0; i < argumentos.size(); i++) {
            ParametroFuncaoNativa parametro = funcao.parametros.get(i);
            Tipo tipoArgumento = analisarExpressao(argumentos.get(i), tabela);

            if (!parametro.tipo().aceita(tipoArgumento)) {
                String mensagem = String.format(
                        "'%s' na posição %d espera argumento do tipo %s mas recebeu do tipo %s na função %s",
                        parametro.nome(), i + 1, parametro.tipo(), tipoArgumento, funcao.nome
                );
                throw new ErroSemantico(mensagem, chamada.getToken());
            }
        }

        return funcao.tipoRetorno;
    }

    private Tipo analisarChamadaFuncao(
            ExpressaoChamadaFuncao chamada, DeclaracaoFuncao funcao, TabelaDeSimbolos tabela
    ) {
        List<Expressao> argumentos = chamada.getArgumentos();
        if (argumentos.size() != funcao.getParametros().size()) {
            String mensagem = "Função '" + funcao.getNome() + "' espera receber " + funcao.getParametros().size()
                    + " argumento(s), mas recebeu " + argumentos.size();
            throw new ErroSemantico(mensagem, chamada.getToken());
        }

        for (int i = 0; i < argumentos.size(); i++) {
            Expressao argumento = argumentos.get(i);
            ParametroFuncao parametro = funcao.getParametros().get(i);
            Tipo tipoParametro = parametro.getTipo();
            boolean esperaVetor = tipoParametro instanceof TipoVetor;
            ExpressaoIdentificador referenciaVetor = getReferenciaVetor(argumento, tabela);

            if (esperaVetor && referenciaVetor == null) {
                String mensagem = "'" + parametro.getNome() + "' posição " + (i + 1) + " espera um vetor";
                throw new ErroSemantico(mensagem, chamada.getToken());
            }
            if (!esperaVetor && referenciaVetor != null) {
                String mensagem = "'" + parametro.getNome() + "' posição " + (i + 1)
                        + " não espera um vetor, mas recebeu '"
                        + referenciaVetor.getIdentificador() + "'";
                throw new ErroSemantico(mensagem, chamada.getToken());
            }

            Tipo tipoArgumento = esperaVetor
                    ? analisarReferenciaVetor(argumento, tabela)
                    : analisarExpressao(argumento, tabela);

            if (!tipoParametro.aceita(tipoArgumento)) {
                String mensagem = "'" + parametro.getNome() + "' posição " + (i + 1) + " espera argumento do tipo "
                        + tipoParametro + " mas recebeu do tipo " + tipoArgumento + " na função "
                        + funcao.getNome();
                throw new ErroSemantico(mensagem, chamada.getToken());
            }
        }

        return funcao.getTipoRetorno();
    }

    // Se a expressão é o nome de um vetor sem índice (possivelmente entre parênteses), retorna seu identificador.
    // É a única forma de usar um vetor sem índice: como argumento para um parâmetro vetor
    private ExpressaoIdentificador getReferenciaVetor(Expressao expressao, TabelaDeSimbolos tabela) {
        if (expressao instanceof ExpressaoIdentificador identificador && identificador.getIndex() == null) {
            Simbolo simbolo = getSimbolo(identificador.getToken(), tabela, identificador.getIdentificador());
            if (simbolo instanceof SimboloVariavel variavel && variavel.isVetor()) {
                return identificador;
            }
        }

        return null;
    }

    // Anota o argumento que referencia um vetor inteiro: seu tipo é o do próprio vetor
    private Tipo analisarReferenciaVetor(Expressao expressao, TabelaDeSimbolos tabela) {
        Tipo tipo = switch (expressao) {
            case ExpressaoIdentificador identificador -> {
                SimboloVariavel variavel = (SimboloVariavel) getSimbolo(
                        identificador.getToken(), tabela, identificador.getIdentificador()
                );
                identificador.setSimbolo(variavel);
                yield variavel.getTipo();
            }
            default -> throw new BugCompilador("Referência a vetor inválida: " + expressao.codigoOriginal());
        };

        expressao.setTipo(tipo);
        return tipo;
    }

    private Simbolo getSimbolo(Token token, TabelaDeSimbolos tabela, String nome) {
        Simbolo simbolo = tabela.getSimbolo(nome);
        if (simbolo == null) {
            throw new ErroSemantico("Variável não declarada: " + nome, token);
        }
        return simbolo;
    }
}
