import static org.junit.Assert.*;

import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

/**
 * Testes que afirmam o comportamento CORRETO (regras R1..R8 do README, seção 8).
 *
 *  - Executados contra o ORIGINAL: devem FALHAR (cada falha prova um defeito do legado).
 *  - Executados contra o REVISADO: devem PASSAR (provam a correção).
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class FalhasLegadoTest {

    private static final double DELTA = 1e-9;

    /** R1: exceção não pode ser engolida: pedido inválido não herda a aprovação do pedido anterior. */
    @Test public void fl01_pagamentoNulo_naoPodeHerdarAprovacaoAnterior() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{100.0}, "PIX", false, 1));
        assertThrows(IllegalArgumentException.class,
                () -> p.processar(new double[]{100.0}, null, false, 1));
    }

    /** R1/R2: precos == null deve ser rejeitado de forma explícita. */
    @Test public void fl02_precosNulo_deveSerRejeitado() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().processar(null, "PIX", false, 1));
    }

    /** R3: preço negativo é entrada inválida (não pode ser descartado em silêncio). */
    @Test public void fl03_precoNegativo_deveSerRejeitado() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().processar(new double[]{-10.0, 40.0}, "PIX", false, 1));
    }

    /** R3: NaN também é inválido (no legado NaN >= 0 é falso e some sem aviso). */
    @Test public void fl04_precoNaN_deveSerRejeitado() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().processar(new double[]{Double.NaN, 10.0}, "PIX", false, 1));
    }

    /** R4: pedido sem itens não pode ser aprovado. */
    @Test public void fl05_pedidoVazio_deveSerRejeitado() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().processar(new double[]{}, "PIX", false, 1));
    }

    /** R3: estouro (soma infinita) não pode gerar pedido aprovado com total Infinity. */
    @Test public void fl06_somaInfinita_deveSerRejeitada() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().processar(new double[]{1e308, 1e308}, "PIX", false, 1));
    }

    /** R5: pedido de valor zero não é aprovado e não altera ultimoTotal (o teste total >= 0 era sempre verdadeiro). */
    @Test public void fl07_pedidoValorZero_naoAprovado() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{50.0}, "PIX", false, 1));
        assertFalse("pedido de valor zero foi aprovado", p.processar(new double[]{0.0}, "PIX", false, 1));
        assertEquals(50.0, p.getUltimoTotal(), DELTA);
    }

    /** R6: forma de pagamento é case-insensitive; "credito" deve receber o acréscimo de 8%. */
    @Test public void fl08_creditoEmMinusculas_deveCobrarAcrescimo() {
        assertEquals(8.0, new ProcessadorPedidos().calcularAcrescimo("credito", 100.0, 3), DELTA);
    }

    /** R6: forma de pagamento desconhecida deve ser rejeitada (não "0% de acréscimo"). */
    @Test public void fl09_formaDesconhecida_deveSerRejeitada() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().calcularAcrescimo("BOLETO", 100.0, 1));
    }

    /** R7: parcelas < 1 é inválido para CREDITO. */
    @Test public void fl10_parcelasInvalidas_deveSerRejeitada() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, -2));
    }

    /** R2: pagamento == null deve gerar erro de argumento claro, não NullPointerException. */
    @Test public void fl11_pagamentoNuloNoCalculo_deveSerArgumentoInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().calcularAcrescimo(null, 100.0, 1));
    }

    /** R8: subtotal negativo ou NaN é inválido no cálculo do acréscimo. */
    @Test public void fl12_subtotalInvalido_deveSerRejeitado() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().calcularAcrescimo("CREDITO", -100.0, 3));
        assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().calcularAcrescimo("CREDITO", Double.NaN, 3));
    }
}
