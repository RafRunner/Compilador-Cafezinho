package src.raiz.semantica;

import src.raiz.ast.NoSintatico;
import src.raiz.tipos.Tipo;
import src.raiz.tipos.TipoVetor;

// Símbolos que guardam valores: variáveis globais, locais e parâmetros de funções
public sealed interface SimboloVariavel extends Simbolo
        permits SimboloVariavelGlobal, SimboloVariavelLocal, SimboloParametro {

    Tipo getTipo();

    default boolean isVetor() {
        return getTipo() instanceof TipoVetor;
    }

    // Nó onde a variável foi declarada. Identifica a variável de forma única, mesmo com nomes repetidos em escopos
    // diferentes
    NoSintatico getDeclaracao();
}
