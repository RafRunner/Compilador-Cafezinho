package src.raiz.compilador.layout;

import org.junit.jupiter.api.Test;
import src.raiz.erros.BugCompilador;
import src.raiz.tipos.TipoPrimitivo;
import src.raiz.tipos.TipoVetor;

import static org.junit.jupiter.api.Assertions.*;

class CalculadoraLayoutTest {

    // Um alvo fictício, diferente do MIPS para as regras aparecerem: ponteiro de 8 bytes e um car de 3 bytes
    // alinhado em 2, que precisa de preenchimento entre os elementos de um vetor
    private static final Alvo ALVO = new Alvo() {
        @Override
        public Medida primitivo(TipoPrimitivo tipo) {
            return switch (tipo) {
                case INTEIRO, FLUTUANTE -> new Medida(4, 4);
                case CARACTERE -> new Medida(3, 2);
                case STRING -> ponteiro();
                case VAZIO -> throw new AssertionError("o vazio não deveria chegar ao alvo");
            };
        }

        @Override
        public Medida ponteiro() {
            return new Medida(8, 8);
        }
    };

    private final CalculadoraLayout layout = new CalculadoraLayout(ALVO);

    @Test
    void primitivosVemDoAlvo() {
        assertEquals(new Medida(4, 4), layout.medida(TipoPrimitivo.INTEIRO));
        assertEquals(new Medida(3, 2), layout.medida(TipoPrimitivo.CARACTERE));
    }

    @Test
    void vetorTemOAlinhamentoDoElementoEPassoArredondado() {
        TipoVetor inteiros = new TipoVetor(TipoPrimitivo.INTEIRO, 10);
        assertEquals(4, layout.passo(inteiros));
        assertEquals(new Medida(40, 4), layout.medida(inteiros));

        // Cada car de 3 bytes começa num múltiplo de 2: passo 4
        TipoVetor caracteres = new TipoVetor(TipoPrimitivo.CARACTERE, 5);
        assertEquals(4, layout.passo(caracteres));
        assertEquals(new Medida(20, 2), layout.medida(caracteres));
    }

    @Test
    void vetorDeVetores() {
        // car[5] ocupa 20 bytes com alinhamento 2, então o passo do vetor de fora também é 20
        TipoVetor matriz = new TipoVetor(new TipoVetor(TipoPrimitivo.CARACTERE, 5), 3);
        assertEquals(20, layout.passo(matriz));
        assertEquals(new Medida(60, 2), layout.medida(matriz));
    }

    @Test
    void vetorSemTamanhoEUmPonteiro() {
        TipoVetor parametro = new TipoVetor(TipoPrimitivo.CARACTERE, null);
        assertEquals(new Medida(8, 8), layout.medida(parametro));
        // O passo continua sendo o dos elementos, que estão no vetor de quem chamou
        assertEquals(4, layout.passo(parametro));
    }

    @Test
    void vazioNaoOcupaMemoria() {
        assertThrows(BugCompilador.class, () -> layout.medida(TipoPrimitivo.VAZIO));
        assertThrows(BugCompilador.class, () -> layout.medida(new TipoVetor(TipoPrimitivo.VAZIO, 2)));
    }
}
