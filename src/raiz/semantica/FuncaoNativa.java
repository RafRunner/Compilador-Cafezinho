package src.raiz.semantica;

import src.raiz.tipos.Tipo;
import src.raiz.tipos.TipoPrimitivo;

import java.util.List;

// Funções que já existem na linguagem, sem precisar ser declaradas. Aqui fica só o que a linguagem define:
// nome e assinatura. Como cada uma é implementada (código no lugar da chamada, rotina, etc) é decisão do backend
public enum FuncaoNativa {

    RAND("rand", TipoPrimitivo.INTEIRO, List.of(new ParametroFuncaoNativa(TipoPrimitivo.INTEIRO, "limiteSuperior"))),
    PISO("piso", TipoPrimitivo.INTEIRO, List.of(new ParametroFuncaoNativa(TipoPrimitivo.FLUTUANTE, "valor"))),
    RAIZ("raiz", TipoPrimitivo.FLUTUANTE, List.of(new ParametroFuncaoNativa(TipoPrimitivo.FLUTUANTE, "valor"))),
    ;

    public final String nome;
    public final Tipo tipoRetorno;
    public final List<ParametroFuncaoNativa> parametros;

    FuncaoNativa(String nome, Tipo tipoRetorno, List<ParametroFuncaoNativa> parametros) {
        this.nome = nome;
        this.tipoRetorno = tipoRetorno;
        this.parametros = parametros;
    }
}
