package comum;

import java.io.Serializable;
import java.util.HashMap;

/**
 * Tabela de marcadores somáticos: para cada SITUAÇÃO percebida, um valor afetivo
 * aprendido para cada uma das 4 ações de movimento (ordem de Acao.MOVIMENTOS).
 * Valor negativo = "sensação ruim" associada à ação; positivo = "sensação boa".
 * Serializável para poder ser guardada no servidor de memória (RMI) e em disco.
 */
public class MarcadoresSomaticos implements Serializable {
    private static final long serialVersionUID = 1L;

    public final String representacao;     // ex.: "EGO" ou "ABS"
    public String ambienteOrigem = "?";
    public int episodiosTreino = 0;
    public final HashMap<String, double[]> tabela = new HashMap<String, double[]>();

    public MarcadoresSomaticos(String representacao) {
        this.representacao = representacao;
    }

    public double[] valores(String situacao) {
        double[] v = tabela.get(situacao);
        if (v == null) {
            v = new double[Acao.MOVIMENTOS.length];
            tabela.put(situacao, v);
        }
        return v;
    }

    public double melhorValor(String situacao) {
        double[] v = valores(situacao);
        double m = v[0];
        for (double x : v) m = Math.max(m, x);
        return m;
    }

    @Override
    public String toString() {
        return "Marcadores[" + representacao + ", origem=" + ambienteOrigem
                + ", episódios=" + episodiosTreino + ", situações=" + tabela.size() + "]";
    }
}
