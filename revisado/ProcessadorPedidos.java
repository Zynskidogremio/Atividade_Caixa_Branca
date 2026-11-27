
import java.util.Locale;

/**
 * Processa pedidos: soma os itens, aplica desconto VIP e acréscimo da forma de pagamento.
 *
 * <p><b>Contrato de erros (versão revisada):</b> argumentos inválidos geram
 * {@link IllegalArgumentException} com mensagem descritiva. Nenhuma exceção é engolida
 * e, quando um pedido é rejeitado por exceção, o estado anterior da instância é preservado.</p>
 *
 * <p><b>Limitação conhecida:</b> valores monetários continuam em {@code double} para manter a
 * assinatura pública do legado; em produção recomenda-se {@code BigDecimal}.</p>
 */
public class ProcessadorPedidos {

    // Regras de negócio nomeadas (no original eram literais "mágicos": 0.08, 0.03, 0.90, 100).
    static final double TAXA_CREDITO_PARCELADO = 0.08;
    static final double TAXA_CREDITO_A_VISTA = 0.03;
    static final double FATOR_DESCONTO_VIP = 0.90;
    static final double LIMITE_DESCONTO_VIP = 100.0;

    /** Formas de pagamento aceitas (substitui as Strings soltas "PIX"/"CREDITO" do switch). */
    enum FormaPagamento {
        PIX, CREDITO;

        /** Converte texto (sem diferenciar maiúsculas/minúsculas e ignorando espaços nas pontas). */
        static FormaPagamento de(String texto) {
            if (texto == null || texto.trim().isEmpty()) {
                throw new IllegalArgumentException("Forma de pagamento é obrigatória");
            }
            try {
                return valueOf(texto.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                // Relança com contexto e causa preservada (não é captura vazia).
                throw new IllegalArgumentException("Forma de pagamento desconhecida: " + texto, e);
            }
        }
    }

    /** Total do último pedido APROVADO. (O atributo 'aprovado' do original foi removido: era a causa do retorno obsoleto.) */
    private double ultimoTotal = 0;

    /**
     * Calcula o acréscimo da forma de pagamento sobre o subtotal.
     *
     * @param pagamento "PIX" (sem acréscimo) ou "CREDITO" (3% à vista, 8% se parcelas &gt; 1)
     * @param subtotal  valor finito e &gt;= 0 (já com desconto, se houver)
     * @param parcelas  número de parcelas; obrigatório &gt;= 1 apenas para CREDITO
     * @return valor do acréscimo (&gt;= 0)
     * @throws IllegalArgumentException se algum argumento for inválido
     */
    public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
        validarValorMonetario(subtotal, "Subtotal");
        FormaPagamento forma = FormaPagamento.de(pagamento);

        if (forma == FormaPagamento.CREDITO) {
            if (parcelas < 1) {
                throw new IllegalArgumentException("Parcelas deve ser >= 1, recebido: " + parcelas);
            }
            double taxa = parcelas > 1 ? TAXA_CREDITO_PARCELADO : TAXA_CREDITO_A_VISTA;
            return subtotal * taxa;
        }
        return 0.0; // PIX
    }

    /**
     * Processa um pedido.
     *
     * @param precos    preços dos itens: não nulo, não vazio, cada valor finito e &gt;= 0
     * @param pagamento forma de pagamento (ver {@link #calcularAcrescimo})
     * @param vip       cliente VIP: 10% de desconto quando subtotal &gt; 100
     * @param parcelas  número de parcelas (usado só no CREDITO)
     * @return {@code true} se o pedido foi aprovado (total &gt; 0); {@code false} se o total
     *         for zero/negativo (estado não é alterado)
     * @throws IllegalArgumentException se algum argumento for inválido (estado preservado)
     */
    public synchronized boolean processar(double[] precos, String pagamento, boolean vip, int parcelas) {
        double subtotal = somarPrecos(precos);

        if (vip && subtotal > LIMITE_DESCONTO_VIP) {
            subtotal = subtotal * FATOR_DESCONTO_VIP;
        }

        double total = subtotal + calcularAcrescimo(pagamento, subtotal, parcelas);
        if (total <= 0) {
            return false; // nada a cobrar: não aprova nem altera ultimoTotal
        }

        ultimoTotal = total; // só chega aqui com tudo validado: atualização atômica do estado
        return true;
    }

    /** @return total do último pedido aprovado (0 se nenhum foi aprovado ainda). */
    public synchronized double getUltimoTotal() {
        return ultimoTotal;
    }

    /** Soma os preços validando cada item (nulo, vazio, negativo, NaN e infinito são rejeitados). */
    private static double somarPrecos(double[] precos) {
        if (precos == null || precos.length == 0) {
            throw new IllegalArgumentException("O pedido deve ter ao menos um item");
        }
        double soma = 0;
        for (int i = 0; i < precos.length; i++) {
            validarValorMonetario(precos[i], "Preço do item no índice " + i);
            soma += precos[i];
        }
        return soma;
    }

    /** Rejeita NaN, infinito e valores negativos. */
    private static void validarValorMonetario(double valor, String descricao) {
        if (Double.isNaN(valor) || Double.isInfinite(valor) || valor < 0) {
            throw new IllegalArgumentException(descricao + " inválido: " + valor);
        }
    }
}
