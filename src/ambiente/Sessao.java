package ambiente;

import comum.Acao;
import comum.Direcao;
import comum.LeituraSensores;
import comum.Pose;
import comum.RelatorioEpisodio;
import comum.ResultadoAcao;

/**
 * Estado de UM robô em UM episódio: pose, pedras restantes e contadores.
 * Cada idRobo tem sua própria sessão, com sua própria cópia das pedras,
 * por isso dois robôs no mesmo servidor não interferem um no outro.
 *
 * A classe não é thread-safe por si só: o ServicoAmbiente sincroniza
 * todo acesso com synchronized(sessao).
 */
final class Sessao {

    static final int LIMITE_PASSOS = 400;

    final String idRobo;
    final int episodio;
    private final Mapa mapa;
    private final boolean[][] pedras = new boolean[Mapa.N][Mapa.N];
    private final boolean[][] visitadas = new boolean[Mapa.N][Mapa.N];

    private int linha, coluna;
    private Direcao orientacao;
    private int passos, colisoes, pedrasRecolhidas, celulasVisitadas;
    private boolean encerrada;

    Sessao(String idRobo, int episodio, Mapa mapa) {
        this.idRobo = idRobo;
        this.episodio = episodio;
        this.mapa = mapa;
        Pose p = mapa.inicio();
        linha = p.linha;
        coluna = p.coluna;
        orientacao = p.orientacao;
        // Pedras repostas a cada episódio.
        for (int l = 0; l < Mapa.N; l++)
            for (int c = 0; c < Mapa.N; c++)
                pedras[l][c] = mapa.temPedraInicial(l, c);
        visitadas[linha][coluna] = true;
        celulasVisitadas = 1;
    }

    int passos() { return passos; }
    boolean encerrada() { return encerrada; }
    Pose pose() { return new Pose(linha, coluna, orientacao); }

    /** Sensores F, D, E, A (obstáculo ou borda) e P (pedra), relativos à orientação. */
    LeituraSensores lerSensores() {
        return new LeituraSensores(
                bloqueadaNa(Acao.FRENTE), bloqueadaNa(Acao.DIREITA),
                bloqueadaNa(Acao.ESQUERDA), bloqueadaNa(Acao.TRAS),
                pedras[linha][coluna]);
    }

    private boolean bloqueadaNa(Acao relativa) {
        Direcao d = orientacao.aplicar(relativa);
        return mapa.bloqueada(linha + d.dLinha, coluna + d.dColuna);
    }

    /** Aplica as regras da Seção 4.2 do enunciado e conta um passo. */
    ResultadoAcao executar(Acao acao) {
        if (encerrada || passos >= LIMITE_PASSOS) {
            encerrada = true;
            return new ResultadoAcao(false, false, false, true, "episódio encerrado: ação ignorada");
        }
        passos++;
        boolean moveu = false, colidiu = false, recolheu = false;
        String mensagem;

        if (acao == Acao.RECOLHER) {
            if (pedras[linha][coluna]) {
                pedras[linha][coluna] = false;
                pedrasRecolhidas++;
                recolheu = true;
                mensagem = "RECOLHER: pedra recolhida em (" + linha + "," + coluna + ")";
            } else {
                mensagem = "RECOLHER: não havia pedra";
            }
        } else {
            // Gira para a direção pedida e tenta avançar uma célula.
            orientacao = orientacao.aplicar(acao);
            int l = linha + orientacao.dLinha, c = coluna + orientacao.dColuna;
            if (mapa.bloqueada(l, c)) {
                colidiu = true;
                colisoes++;
                mensagem = acao + ": colisão, permanece em (" + linha + "," + coluna + ") voltado a " + orientacao;
            } else {
                linha = l;
                coluna = c;
                moveu = true;
                if (!visitadas[l][c]) {
                    visitadas[l][c] = true;
                    celulasVisitadas++;
                }
                mensagem = acao + ": moveu para (" + l + "," + c + ") voltado a " + orientacao;
            }
        }
        boolean limite = passos >= LIMITE_PASSOS;
        if (limite) encerrada = true;
        return new ResultadoAcao(moveu, colidiu, recolheu, limite, mensagem);
    }

    /** Métricas reais (verdade do servidor). Encerra a sessão. */
    RelatorioEpisodio relatorio() {
        encerrada = true;
        return new RelatorioEpisodio(episodio, passos, colisoes, celulasVisitadas,
                mapa.celulasLivres(), pedrasRecolhidas, mapa.totalPedras());
    }
}
