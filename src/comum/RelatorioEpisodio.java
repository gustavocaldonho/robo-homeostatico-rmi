package comum;

import java.io.Serializable;

/**
 * "Verdade-terreno" de um episódio, calculada pelo SERVIDOR (que conhece o mapa real).
 * Usada para medir o aprendizado sem depender do que o robô acredita.
 */
public class RelatorioEpisodio implements Serializable {
    private static final long serialVersionUID = 1L;

    public final int episodio;
    public final int passos;
    public final int colisoes;
    public final int celulasVisitadas;
    public final int celulasLivres;
    public final int pedrasRecolhidas;
    public final int pedrasTotal;

    public RelatorioEpisodio(int episodio, int passos, int colisoes, int celulasVisitadas,
                             int celulasLivres, int pedrasRecolhidas, int pedrasTotal) {
        this.episodio = episodio;
        this.passos = passos;
        this.colisoes = colisoes;
        this.celulasVisitadas = celulasVisitadas;
        this.celulasLivres = celulasLivres;
        this.pedrasRecolhidas = pedrasRecolhidas;
        this.pedrasTotal = pedrasTotal;
    }

    public double cobertura() {
        return 100.0 * celulasVisitadas / celulasLivres;
    }

    @Override
    public String toString() {
        return String.format("ep%02d passos=%d colisões=%d cobertura=%d/%d (%.0f%%) pedras=%d/%d",
                episodio, passos, colisoes, celulasVisitadas, celulasLivres, cobertura(),
                pedrasRecolhidas, pedrasTotal);
    }
}
