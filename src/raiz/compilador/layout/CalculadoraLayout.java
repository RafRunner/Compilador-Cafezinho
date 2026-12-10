package src.raiz.compilador.layout;

import src.raiz.erros.BugCompilador;
import src.raiz.tipos.Tipo;
import src.raiz.tipos.TipoPrimitivo;
import src.raiz.tipos.TipoVetor;

// Onde cada valor fica na memória. O Tipo diz só a forma, que é o que a linguagem define; o tamanho e o alinhamento
// são do alvo. As regras de composição são as do C e valem para qualquer alvo: só as medidas dos primitivos e do
// ponteiro vêm do Alvo. Um backend que não calcula layout, como um que gere LLVM IR, não precisa dela
public final class CalculadoraLayout {

    private final Alvo alvo;

    public CalculadoraLayout(Alvo alvo) {
        this.alvo = alvo;
    }

    public Medida medida(Tipo tipo) {
        return switch (tipo) {
            case TipoPrimitivo primitivo -> {
                if (primitivo.isVazio()) {
                    throw new BugCompilador("Tipo vazio não ocupa memória: não é tipo de valor");
                }
                yield alvo.primitivo(primitivo);
            }
            // Um vetor sem tamanho só existe como parâmetro, que recebe o endereço do vetor de quem chamou
            case TipoVetor vetor when !vetor.isTamanhoConhecido() -> alvo.ponteiro();
            case TipoVetor vetor -> new Medida(
                    passo(vetor) * vetor.tamanho(), medida(vetor.elemento()).alinhamento()
            );
        };
    }

    // A distância entre dois elementos vizinhos do vetor: o tamanho do elemento, arredondado para o alinhamento dele
    // para que todos os elementos fiquem alinhados
    public int passo(TipoVetor vetor) {
        Medida elemento = medida(vetor.elemento());
        return Medida.alinhar(elemento.tamanho(), elemento.alinhamento());
    }
}
