package robo;

import comum.Acao;
import comum.AmbienteRemoto;
import comum.Direcao;
import comum.LeituraSensores;
import comum.Pose;
import comum.ResultadoAcao;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Queue;

/**
 * Self autobiográfico (versão espacial): odometria e memória dos locais.
 *
 * O robô só conhece a pose inicial e a dimensão da matriz. A partir daí
 * mantém a própria posição somando os movimentos que o ambiente confirmou
 * (ResultadoAcao.moveu), registra as células por onde passou e o que os
 * sensores revelaram sobre as vizinhas (livre ou bloqueada).
 * A memória é reiniciada a cada episódio.
 */
public final class MemoriaLocais {

    private static final int N = AmbienteRemoto.DIMENSAO;

    private final boolean[][] visitada = new boolean[N][N];
    private final boolean[][] livreConhecida = new boolean[N][N];
    private int linha, coluna;
    private Direcao orientacao;
    private int revisitas;

    public MemoriaLocais(Pose inicial) {
        linha = inicial.linha;
        coluna = inicial.coluna;
        orientacao = inicial.orientacao;
        visitada[linha][coluna] = true;
        livreConhecida[linha][coluna] = true;
    }

    public int revisitas() { return revisitas; }
    public Pose pose() { return new Pose(linha, coluna, orientacao); }

    /** Registra o que os quatro sensores de obstáculo revelam ao redor. */
    public void observar(LeituraSensores s) {
        for (Acao relativa : Acao.MOVIMENTOS) {
            if (!s.obstaculo(relativa)) {
                Direcao d = orientacao.aplicar(relativa);
                int l = linha + d.dLinha, c = coluna + d.dColuna;
                if (dentro(l, c)) livreConhecida[l][c] = true;
            }
        }
    }

    /**
     * Odometria: aplica a ação que acabou de ser executada.
     * @return true se o robô entrou numa célula ainda não visitada
     */
    public boolean atualizar(Acao acao, ResultadoAcao r) {
        if (!acao.ehMovimento()) return false;
        orientacao = orientacao.aplicar(acao);   // gira mesmo quando colide
        if (!r.moveu) return false;
        linha += orientacao.dLinha;
        coluna += orientacao.dColuna;
        livreConhecida[linha][coluna] = true;
        if (visitada[linha][coluna]) {
            revisitas++;
            return false;
        }
        visitada[linha][coluna] = true;
        return true;
    }

    /**
     * Codificação da situação (chave da tabela de marcadores), EGOCÊNTRICA:
     * para cada direção relativa (Frente, Direita, Esquerda, Atrás) um símbolo
     *   B = sensor indica bloqueio,  N = livre e nunca visitada,  V = livre e já visitada.
     * Ex.: "F=B D=N E=V A=V". São no máximo 3^4 = 81 situações.
     * Não usa coordenadas nem orientação absoluta, por isso pode valer em outro mapa.
     */
    public String situacao(LeituraSensores s) {
        StringBuilder sb = new StringBuilder();
        String[] nomes = {"F", "D", "E", "A"};
        for (int i = 0; i < Acao.MOVIMENTOS.length; i++) {
            Acao relativa = Acao.MOVIMENTOS[i];
            char simbolo;
            if (s.obstaculo(relativa)) simbolo = 'B';
            else simbolo = vizinhaVisitada(relativa) ? 'V' : 'N';
            if (i > 0) sb.append(' ');
            sb.append(nomes[i]).append('=').append(simbolo);
        }
        return sb.toString();
    }

    private boolean vizinhaVisitada(Acao relativa) {
        Direcao d = orientacao.aplicar(relativa);
        int l = linha + d.dLinha, c = coluna + d.dColuna;
        return dentro(l, c) && visitada[l][c];
    }

    /** Há algum vizinho livre ainda não visitado? */
    public boolean temVizinhoNovo(LeituraSensores s) {
        for (Acao relativa : Acao.MOVIMENTOS) {
            if (!s.obstaculo(relativa) && !vizinhaVisitada(relativa)) return true;
        }
        return false;
    }

    /** Todas as células livres conhecidas já foram visitadas? */
    public boolean explorada() {
        for (int l = 0; l < N; l++)
            for (int c = 0; c < N; c++)
                if (livreConhecida[l][c] && !visitada[l][c]) return false;
        return true;
    }

    /**
     * Deliberação: busca em largura, só por células sabidamente livres, até a
     * célula livre e não visitada mais próxima. Devolve a ação RELATIVA do
     * primeiro passo do caminho, ou null se não houver alvo.
     */
    public Acao passoAteCelulaNova() {
        int origem = linha * N + coluna;
        int[] anterior = new int[N * N];
        Arrays.fill(anterior, -1);
        anterior[origem] = origem;
        Queue<Integer> fila = new ArrayDeque<Integer>();
        fila.add(origem);
        int alvo = -1;
        while (!fila.isEmpty() && alvo < 0) {
            int atual = fila.remove();
            for (Direcao d : Direcao.values()) {
                int l = atual / N + d.dLinha, c = atual % N + d.dColuna;
                if (!dentro(l, c) || !livreConhecida[l][c] || anterior[l * N + c] >= 0) continue;
                anterior[l * N + c] = atual;
                if (!visitada[l][c]) { alvo = l * N + c; break; }
                fila.add(l * N + c);
            }
        }
        if (alvo < 0) return null;
        int passo = alvo;
        while (anterior[passo] != origem) passo = anterior[passo];
        for (Direcao d : Direcao.values()) {
            int l = linha + d.dLinha, c = coluna + d.dColuna;
            if (dentro(l, c) && l * N + c == passo) {
                return orientacao.relativaPara(d);
            }
        }
        return null;
    }

    private static boolean dentro(int l, int c) {
        return l >= 0 && l < N && c >= 0 && c < N;
    }
}
