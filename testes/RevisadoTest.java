import static org.junit.Assert.*;

import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

/** Testes específicos da versão REVISADA (regressão numérica + novos comportamentos). */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class RevisadoTest {

    private static final double DELTA = 1e-9;

    private static class AcrescimoFixo extends ProcessadorPedidos {
        private final double valor;
        AcrescimoFixo(double valor) { this.valor = valor; }
        @Override
        public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
            return valor;
        }
    }

    private static class AcrescimoComFalha extends ProcessadorPedidos {
        @Override
        public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
            throw new IllegalStateException("falha simulada");
        }
    }

    // ---- regressão: mesmos resultados do original para entradas válidas ----
    @Test public void rv01_pix() {
        assertEquals(0.0, new ProcessadorPedidos().calcularAcrescimo("PIX", 100.0, 1), DELTA);
    }
    @Test public void rv02_creditoParcelado() {
        assertEquals(8.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, 3), DELTA);
    }
    @Test public void rv03_creditoAVista() {
        assertEquals(3.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, 1), DELTA);
    }
    @Test public void rv04_creditoLimiteDuasParcelas() {
        assertEquals(8.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, 2), DELTA);
    }
    @Test public void rv05_precosValidos() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{50.0, 30.0}, "PIX", false, 1));
        assertEquals(80.0, p.getUltimoTotal(), DELTA);
    }
    @Test public void rv06_vipNoLimite_semDesconto() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{100.0}, "PIX", true, 1));
        assertEquals(100.0, p.getUltimoTotal(), DELTA);
    }
    @Test public void rv07_vipAcimaDoLimite_comDesconto() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{100.01}, "PIX", true, 1));
        assertEquals(90.009, p.getUltimoTotal(), DELTA);
    }
    @Test public void rv08_creditoParceladoComVip() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{200.0}, "CREDITO", true, 3));
        assertEquals(194.4, p.getUltimoTotal(), 1e-6);
    }

    // ---- novos comportamentos ----
    /** Entrada com espaços e caixa mista é normalizada. */
    @Test public void rv10_formaPagamentoNormalizada() {
        assertEquals(8.0, new ProcessadorPedidos().calcularAcrescimo("  Credito ", 100.0, 3), DELTA);
    }

    /** PIX não depende de parcelas (parcelas só é validada para CREDITO). */
    @Test public void rv11_pixIgnoraParcelas() {
        assertEquals(0.0, new ProcessadorPedidos().calcularAcrescimo("PIX", 100.0, 0), DELTA);
    }

    /** Pedido rejeitado por exceção NÃO altera o estado anterior. */
    @Test public void rv12_pedidoInvalido_preservaEstado() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{80.0}, "PIX", false, 1));
        assertThrows(IllegalArgumentException.class,
                () -> p.processar(new double[]{10.0}, "BOLETO", false, 1));
        assertEquals(80.0, p.getUltimoTotal(), DELTA);
    }

    /** Dois pedidos válidos: ultimoTotal acompanha o mais recente. */
    @Test public void rv13_doisPedidosValidos() {
        ProcessadorPedidos p = new ProcessadorPedidos();
        assertTrue(p.processar(new double[]{10.0}, "PIX", false, 1));
        assertTrue(p.processar(new double[]{20.0}, "CREDITO", false, 1));
        assertEquals(20.6, p.getUltimoTotal(), 1e-9);
    }

    /** Dublê: acréscimo absurdo que zere/negative o total => pedido não aprovado, estado intacto. */
    @Test public void rv14_totalNaoPositivo_viaDuble() {
        ProcessadorPedidos p = new AcrescimoFixo(-500.0);
        assertFalse(p.processar(new double[]{100.0}, "PIX", false, 1));
        assertEquals(0.0, p.getUltimoTotal(), DELTA);
    }

    /** Falha inesperada do colaborador propaga (não é mais engolida). */
    @Test public void rv15_falhaInesperadaPropaga() {
        ProcessadorPedidos p = new AcrescimoComFalha();
        assertThrows(IllegalStateException.class,
                () -> p.processar(new double[]{10.0}, "PIX", false, 1));
        assertEquals(0.0, p.getUltimoTotal(), DELTA);
    }

    /** Mensagem de erro é útil (diagnosticável). */
    @Test public void rv16_mensagemDeErroDescritiva() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().processar(new double[]{-1.0}, "PIX", false, 1));
        assertTrue(e.getMessage().contains("índice 0"));
    }
}
