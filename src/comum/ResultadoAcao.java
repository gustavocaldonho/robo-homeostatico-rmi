package comum;

import java.io.Serializable;

/** Resposta do ambiente a uma ação solicitada pelo robô. */
public class ResultadoAcao implements Serializable {
    private static final long serialVersionUID = 1L;

    public final boolean moveu;            // o robô mudou de célula
    public final boolean colidiu;          // tentou avançar contra obstáculo/borda
    public final boolean pedraRecolhida;   // RECOLHER teve sucesso
    public final boolean limiteAtingido;   // o servidor encerrou o episódio por limite de passos
    public final String mensagem;

    public ResultadoAcao(boolean moveu, boolean colidiu, boolean pedraRecolhida,
                         boolean limiteAtingido, String mensagem) {
        this.moveu = moveu;
        this.colidiu = colidiu;
        this.pedraRecolhida = pedraRecolhida;
        this.limiteAtingido = limiteAtingido;
        this.mensagem = mensagem;
    }

    @Override
    public String toString() { return mensagem; }
}
