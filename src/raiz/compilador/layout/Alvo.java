package src.raiz.compilador.layout;

import src.raiz.tipos.TipoPrimitivo;

// As medidas que dependem da arquitetura. O resto do layout sai delas, pelas regras da CalculadoraLayout
public interface Alvo {

    // Nunca é chamado para o vazio, que não é tipo de valor
    Medida primitivo(TipoPrimitivo tipo);

    // Um endereço: como um vetor é passado como parâmetro
    Medida ponteiro();
}
