import static org.junit.Assert.*;

import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

/**
 * Testes de CAIXA BRANCA sobre o código ORIGINAL (original/ProcessadorPedidos.java).
 *
 * Cada teste cobre um caminho básico independente (ver README, seções 5 e 7).
 * Eles descrevem o comportamento REAL do legado, portanto devem PASSAR no original.
 * Os defeitos do legado são demonstrados em FalhasLegadoTest (testes que falham).
 *
 * Numeração dos nós conforme diagramas/cfg_calcularAcrescimo.dot e cfg_processar.dot.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class OriginalCaminhosBasicosTest {

    private static final double DELTA = 1e-9;

    /** Dublê (stub por herança): força o valor devolvido por calcularAcrescimo(). */
    private static class AcrescimoFixo extends ProcessadorPedidos {
        private final double valor;
        AcrescimoFixo(double valor) { this.valor = valor; }
        @Override
        public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
            return valor;
        }
    }

    /** Dublê: simula falha inesperada (RuntimeException que não seja NPE) na colaboração. */
    private static class AcrescimoComFalha extends ProcessadorPedidos {
        @Override
        public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
            throw new IllegalStateException("falha simulada");
        }
    }

    // ===================== calcularAcrescimo (V(G) = 4) =====================

    /** CA-P1: 1-2-3-4-10-11 */
    @Test public void ct01_pix() {
        assertEquals(0.0, new ProcessadorPedidos().calcularAcrescimo("PIX", 100.0, 1), DELTA);
    }

    /** CA-P2: 1-2-5-6-8-10-11 */
    @Test public void ct02_creditoParcelado() {
        assertEquals(8.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, 3), DELTA);
    }

    /** CA-P3: 1-2-5-7-8-10-11 */
    @Test public void ct03_creditoAVista() {
        assertEquals(3.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, 1), DELTA);
    }

    /** CA-P4: 1-2-9-10-11 */
    @Test public void ct04_formaDesconhecida() {
        assertEquals(0.0, new ProcessadorPedidos().calcularAcrescimo("BOLETO", 100.0, 1), DELTA);
    }

    /** Limite do predicado parcelas > 1 (CA-P2 com parcelas = 2). */
    @Test public void ct05_creditoLimiteDuasParcelas() {
        assertEquals(8.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, 2), DELTA);
    }

    /** Aresta excepcional do nó 2: switch(null) lança NullPointerException (não entra no V(G)). */
    @Test public void ct06_pagamentoNulo_lancaNPE() {
        assertThrows(NullPointerException.class,
                () -> new ProcessadorPedidos().calcularAcrescimo(null, 100.0, 1));
    }

    // ========================= processar (V(G) = 8) =========================

    /** PR-P1: 1-2-3-7-10-11-12-14-15 (laço com 0 iterações, sem VIP, aprovado). */
    @Test public void ct10_pedidoVazio_aprovadoComTotalZero() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{}, "PIX", false, 1));
        assertEquals(0.0, p.getUltimoTotal(), DELTA);
    }

    /** PR-P2: 1-2-3-4-5-6-3-7-10-11-12-14-15 (preços válidos). */
    @Test public void ct11_precosValidos() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{50.0, 30.0}, "PIX", false, 1));
        assertEquals(80.0, p.getUltimoTotal(), DELTA);
    }

    /** PR-P3: 1-2-3-4-6-3-7-10-11-12-14-15 (preço negativo é ignorado em silêncio). */
    @Test public void ct12_precoNegativoIgnorado() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{-10.0, 40.0}, "PIX", false, 1));
        assertEquals(40.0, p.getUltimoTotal(), DELTA);
    }

    /** PR-P4: ...3-7-8-10... (VIP, mas subtotal = 100 NÃO é > 100: sem desconto). */
    @Test public void ct13_vipNoLimite_semDesconto() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{100.0}, "PIX", true, 1));
        assertEquals(100.0, p.getUltimoTotal(), DELTA);
    }

    /** PR-P5: ...3-7-8-9-10... (VIP e subtotal > 100: desconto de 10%). */
    @Test public void ct14_vipAcimaDoLimite_comDesconto() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{200.0}, "PIX", true, 1));
        assertEquals(180.0, p.getUltimoTotal(), DELTA);
    }

    /** PR-P6: ...10-11-14-15 (total < 0). Inalcançável com o código real; atingido via dublê. */
    @Test public void ct15_totalNegativo_viaDuble() {
        ProcessadorPedidos p = new AcrescimoFixo(-500.0);
        assertFalse(p.processar(new double[]{100.0}, "PIX", false, 1));
        assertEquals(0.0, p.getUltimoTotal(), DELTA);
    }

    /** PR-P7 (excepcional): 1-2-3-13-14-15 (precos == null => NPE em precos.length, engolida). */
    @Test public void ct16_precosNulo_excecaoEngolida() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertFalse(p.processar(null, "PIX", false, 1));
        assertEquals(0.0, p.getUltimoTotal(), DELTA);
    }

    /** PR-P8 (excepcional, interação): 1-2-3-7-10-13-14-15 (NPE vem de calcularAcrescimo). */
    @Test public void ct17_pagamentoNulo_excecaoDoCalleeEngolidaPeloCaller() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertFalse(p.processar(new double[]{}, null, false, 1));
        assertEquals(0.0, p.getUltimoTotal(), DELTA);
    }

    // ================= interação processar -> calcularAcrescimo =================

    /** Acréscimo incide sobre o subtotal JÁ com desconto VIP: 200 -> 180 -> 180 * 1,08. */
    @Test public void ct18_creditoParceladoComVip() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{200.0}, "CREDITO", true, 3));
        assertEquals(194.4, p.getUltimoTotal(), 1e-6);
    }

    /** CA-P3 chamado por processar: 100 + 3%. */
    @Test public void ct19_creditoAVista() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{100.0}, "CREDITO", false, 1));
        assertEquals(103.0, p.getUltimoTotal(), DELTA);
    }

    /** CA-P4 chamado por processar: forma desconhecida não gera acréscimo. */
    @Test public void ct20_formaDesconhecida() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{100.0}, "BOLETO", false, 1));
        assertEquals(100.0, p.getUltimoTotal(), DELTA);
    }

    /** Limite superior do desconto: 100,01 > 100 aplica 10%. */
    @Test public void ct21_vipLogoAcimaDoLimite() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{100.01}, "PIX", true, 1));
        assertEquals(90.009, p.getUltimoTotal(), 1e-9);
    }

    /** Invariante com o código real: só preços negativos => total 0, nunca negativo (ramo 11->14 inatingível). */
    @Test public void ct22_somenteNegativos_totalNuncaNegativo() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{-5.0, -1.0}, "CREDITO", true, 3));
        assertEquals(0.0, p.getUltimoTotal(), DELTA);
    }

    /** Catch genérico: QUALQUER RuntimeException do callee é engolida (aqui IllegalStateException). */
    @Test public void ct23_falhaInesperadaNoCallee_engolida() {
        ProcessadorPedidos p = new AcrescimoComFalha();
        assertFalse(p.processar(new double[]{10.0}, "PIX", false, 1));
        assertEquals(0.0, p.getUltimoTotal(), DELTA);
    }
}
