package src.raiz.compilador.mips32;

import src.raiz.compilador.layout.Alvo;
import src.raiz.compilador.layout.CalculadoraLayout;
import src.raiz.compilador.layout.Medida;
import src.raiz.erros.BugCompilador;
import src.raiz.tipos.TipoPrimitivo;

// O MIPS32 tem palavras e endereços de 4 bytes. O car ocupa 1 byte, lido com lbu e escrito com sb
enum AlvoMIPS32 implements Alvo {
    INSTANCIA;

    static final CalculadoraLayout LAYOUT = new CalculadoraLayout(INSTANCIA);

    private static final Medida PALAVRA = new Medida(4, 4);

    @Override
    public Medida primitivo(TipoPrimitivo tipo) {
        return switch (tipo) {
            case INTEIRO, FLUTUANTE -> PALAVRA; // int de 32 bits, flut de precisão simples
            case CARACTERE -> new Medida(1, 1);
            case STRING -> ponteiro();          // o endereço dos seus bytes
            case VAZIO -> throw new BugCompilador("Tipo vazio sendo usado como valor!");
        };
    }

    @Override
    public Medida ponteiro() {
        return PALAVRA;
    }
}
