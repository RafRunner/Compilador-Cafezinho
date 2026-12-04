package src.raiz.compilador.layout;

// Quanto um valor ocupa na memória e em que múltiplo de endereço ele pode começar, ambos em bytes
public record Medida(int tamanho, int alinhamento) {

    // O primeiro múltiplo do alinhamento a partir do deslocamento
    public static int alinhar(int deslocamento, int alinhamento) {
        return (deslocamento + alinhamento - 1) / alinhamento * alinhamento;
    }
}
