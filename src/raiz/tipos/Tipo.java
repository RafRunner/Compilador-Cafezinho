package src.raiz.tipos;

// O tipo de um valor, como o analisador semântico e os backends o enxergam. É a estrutura do tipo, não a forma como
// ele foi escrito: "int v[10]" e uma futura "v: int[10]" têm o mesmo TipoVetor. A sintaxe fica nos nós TipoNo da AST
public sealed interface Tipo permits TipoPrimitivo, TipoVetor {

    default boolean isNumerico() {
        return false;
    }

    default boolean isFlutuante() {
        return false;
    }

    default boolean isVazio() {
        return false;
    }

    // Se um valor do tipo 'valor' pode ser usado onde se espera este tipo (atribuição, argumento, retorno). A
    // linguagem não tem conversões implícitas, então é a igualdade, a não ser onde um tipo diz o contrário
    default boolean aceita(Tipo valor) {
        return equals(valor);
    }
}
