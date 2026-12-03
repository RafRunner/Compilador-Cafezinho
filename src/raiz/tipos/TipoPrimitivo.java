package src.raiz.tipos;

// Os tipos que já existem na linguagem
public enum TipoPrimitivo implements Tipo {
    INTEIRO("int"),
    FLUTUANTE("flut"),
    CARACTERE("car"),
    VAZIO("vazio"),

    // Tipos de uso interno do compilador:
    STRING("string");

    private final String lexema;

    TipoPrimitivo(String lexema) {
        this.lexema = lexema;
    }

    public String getLexema() {
        return lexema;
    }

    @Override
    public boolean isNumerico() {
        return this == INTEIRO || this == FLUTUANTE;
    }

    @Override
    public boolean isFlutuante() {
        return this == FLUTUANTE;
    }

    @Override
    public boolean isVazio() {
        return this == VAZIO;
    }

    @Override
    public String toString() {
        return lexema;
    }
}
