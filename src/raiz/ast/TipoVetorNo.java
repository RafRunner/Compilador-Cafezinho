package src.raiz.ast;

import src.raiz.tipos.TipoVetor;

// Um vetor de elementos do tipo de dentro. Na sintaxe atual, herdada do C, as dimensões ficam depois do nome da
// variável ("int v[10]"), então o nó não aparece inteiro num lugar só do código: quem declara a variável reconstrói
// a declaração a partir dele. O token é o do tipo dos elementos
public final class TipoVetorNo extends TipoNo {

    private final TipoNo elemento;
    private final Integer tamanho; // null num parâmetro: "int v[]" aceita vetores de qualquer tamanho

    public TipoVetorNo(TipoNo elemento, Integer tamanho) {
        super(elemento.getToken());
        this.elemento = elemento;
        this.tamanho = tamanho;
    }

    public TipoNo getElemento() {
        return elemento;
    }

    public Integer getTamanho() {
        return tamanho;
    }

    @Override
    public TipoVetor getTipo() {
        return new TipoVetor(elemento.getTipo(), tamanho);
    }

    // O tipo sem as dimensões de vetor: o que vem antes do nome numa declaração
    public static TipoNo base(TipoNo tipo) {
        return tipo instanceof TipoVetorNo vetor ? base(vetor.elemento) : tipo;
    }

    // As dimensões de vetor, como vêm depois do nome numa declaração: "[10]", ou "" para um tipo que não é vetor
    public static String dimensoes(TipoNo tipo) {
        if (tipo instanceof TipoVetorNo vetor) {
            return "[" + (vetor.tamanho != null ? vetor.tamanho : "") + "]" + dimensoes(vetor.elemento);
        }
        return "";
    }

    @Override
    public String codigoOriginal() {
        return base(this).codigoOriginal() + dimensoes(this);
    }

    @Override
    public String toString() {
        return base(this) + dimensoes(this);
    }
}
