package comum;

import java.io.Serializable;

/**
 * Leitura dos cinco sensores do robô, sempre RELATIVA à sua orientação.
 * frente/direita/esquerda/tras = true  -> há obstáculo OU borda da matriz na célula vizinha.
 * pedra = true                         -> sensor de barriga (P) detectou pedra na célula atual.
 */
public class LeituraSensores implements Serializable {
    private static final long serialVersionUID = 1L;

    public final boolean frente;
    public final boolean direita;
    public final boolean esquerda;
    public final boolean tras;
    public final boolean pedra;

    public LeituraSensores(boolean frente, boolean direita, boolean esquerda, boolean tras, boolean pedra) {
        this.frente = frente;
        this.direita = direita;
        this.esquerda = esquerda;
        this.tras = tras;
        this.pedra = pedra;
    }

    /** Há obstáculo na direção relativa indicada? */
    public boolean obstaculo(Acao relativa) {
        switch (relativa) {
            case FRENTE:   return frente;
            case DIREITA:  return direita;
            case ESQUERDA: return esquerda;
            case TRAS:     return tras;
            default: throw new IllegalArgumentException(relativa.toString());
        }
    }

    @Override
    public String toString() {
        return "F=" + b(frente) + " D=" + b(direita) + " E=" + b(esquerda)
             + " A=" + b(tras) + " P=" + b(pedra);
    }

    private static int b(boolean v) { return v ? 1 : 0; }
}
