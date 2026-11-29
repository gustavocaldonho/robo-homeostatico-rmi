package robo;

import comum.Acao;
import comum.LeituraSensores;
import comum.MarcadoresSomaticos;

import java.util.Random;

/**
 * Cérebro do robô: decisão em três camadas e aprendizado dos marcadores.
 *
 *  1. Reflexo (inato): se o sensor P está ativo, RECOLHER.
 *  2. Deliberação (self autobiográfico): se a emoção aciona a memória
 *     (TEDIO ou ANGUSTIA) e não há vizinho livre novo, caminha pela memória
 *     até a célula livre não visitada mais próxima.
 *  3. Marcadores somáticos: softmax sobre M(s, a) com a temperatura da
 *     emoção vigente. NENHUMA ação é proibida pelo sensor de obstáculo:
 *     com a tabela zerada, as quatro direções têm a mesma chance, e é a
 *     "sensação ruim" da colisão que ensina a não avançar contra obstáculos.
 *
 * Aprendizado por diferença temporal, com a recompensa vinda do corpo:
 *   M(s,a) <- M(s,a) + alfa [ r + gama max_a' M(s',a') - M(s,a) ]
 */
public final class Cerebro {

    public static final double ALFA = 0.5;
    public static final double GAMA = 0.9;
    public static final String REPRESENTACAO = "EGO";

    /** Camada que produziu a última decisão (para o log). */
    public enum Camada { REFLEXO, DELIBERACAO, MARCADORES }

    private final MarcadoresSomaticos marcadores;
    private final Random aleatorio;
    private Camada ultimaCamada = Camada.MARCADORES;

    public Cerebro(MarcadoresSomaticos carregados, long semente) {
        if (carregados == null) {
            marcadores = new MarcadoresSomaticos(REPRESENTACAO);
        } else if (!REPRESENTACAO.equals(carregados.representacao)) {
            throw new IllegalArgumentException("Marcadores com representação " + carregados.representacao
                    + " não servem para este robô (" + REPRESENTACAO + ")");
        } else {
            marcadores = carregados;
        }
        aleatorio = new Random(semente);
    }

    public MarcadoresSomaticos marcadores() { return marcadores; }
    public Camada ultimaCamada() { return ultimaCamada; }

    public Acao decidir(LeituraSensores sensores, MemoriaLocais memoria, Emocao emocao) {
        // 1. Reflexo
        if (sensores.pedra) {
            ultimaCamada = Camada.REFLEXO;
            return Acao.RECOLHER;
        }
        // 2. Deliberação pela memória de locais
        if (emocao.usaMemoria && !memoria.temVizinhoNovo(sensores)) {
            Acao caminho = memoria.passoAteCelulaNova();
            if (caminho != null) {
                ultimaCamada = Camada.DELIBERACAO;
                return caminho;
            }
        }
        // 3. Marcadores somáticos (softmax)
        ultimaCamada = Camada.MARCADORES;
        return softmax(marcadores.valores(memoria.situacao(sensores)), emocao.temperatura);
    }

    /** Sorteia uma ação com probabilidade proporcional a exp(M/tau). */
    Acao softmax(double[] m, double tau) {
        double[] p = probabilidades(m, tau);
        double sorteio = aleatorio.nextDouble();
        double acumulado = 0;
        for (int i = 0; i < p.length; i++) {
            acumulado += p[i];
            if (sorteio < acumulado) return Acao.MOVIMENTOS[i];
        }
        return Acao.MOVIMENTOS[p.length - 1];
    }

    /** Probabilidades da softmax. Subtrai o maior valor para evitar estouro numérico. */
    public static double[] probabilidades(double[] m, double tau) {
        double maior = Double.NEGATIVE_INFINITY;
        for (double v : m) maior = Math.max(maior, v);
        double[] p = new double[m.length];
        double soma = 0;
        for (int i = 0; i < m.length; i++) {
            p[i] = Math.exp((m[i] - maior) / tau);
            soma += p[i];
        }
        for (int i = 0; i < m.length; i++) p[i] /= soma;
        return p;
    }

    /**
     * Atualiza o marcador da ação de movimento tomada na situação s.
     * RECOLHER é reflexo inato e não entra na tabela.
     *
     * @param terminal se o episódio terminou (não há futuro a considerar)
     */
    public void aprender(String s, Acao acao, double recompensa, String proxima, boolean terminal) {
        if (!acao.ehMovimento()) return;
        double[] valores = marcadores.valores(s);
        int i = acao.ordinal();   // FRENTE, DIREITA, ESQUERDA, TRAS = 0..3 (ordem de Acao.MOVIMENTOS)
        double futuro = terminal ? 0 : marcadores.melhorValor(proxima);
        valores[i] += ALFA * (recompensa + GAMA * futuro - valores[i]);
    }
}
