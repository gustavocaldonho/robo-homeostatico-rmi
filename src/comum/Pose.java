package comum;

import java.io.Serializable;

/** Posição (linha, coluna) e orientação do robô. Objeto imutável, trafega por valor no RMI. */
public class Pose implements Serializable {
    private static final long serialVersionUID = 1L;

    public final int linha;
    public final int coluna;
    public final Direcao orientacao;

    public Pose(int linha, int coluna, Direcao orientacao) {
        this.linha = linha;
        this.coluna = coluna;
        this.orientacao = orientacao;
    }

    @Override
    public String toString() {
        return "(" + linha + "," + coluna + ")" + orientacao.name().charAt(0);
    }
}
