package src.raiz.tipos;

// Vetor de elementos de um tipo. O tamanho é null quando não é conhecido: num parâmetro, "int v[]" recebe vetores
// de qualquer tamanho
public record TipoVetor(Tipo elemento, Integer tamanho) implements Tipo {

    public boolean isTamanhoConhecido() {
        return tamanho != null;
    }

    // Um vetor sem tamanho aceita vetores de qualquer tamanho com o mesmo tipo de elemento
    @Override
    public boolean aceita(Tipo valor) {
        if (isTamanhoConhecido()) {
            return equals(valor);
        }
        return valor instanceof TipoVetor outro && elemento.equals(outro.elemento);
    }

    @Override
    public String toString() {
        return elemento + "[" + (isTamanhoConhecido() ? tamanho : "") + "]";
    }
}
