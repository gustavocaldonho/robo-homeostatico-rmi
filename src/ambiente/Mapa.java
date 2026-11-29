package ambiente;

import comum.AmbienteRemoto;
import comum.Direcao;
import comum.Pose;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

/**
 * Mapa real do ambiente, lido de um arquivo texto (R, #, P, .).
 * Só o ServidorAmbiente conhece esta classe: o robô nunca a acessa.
 * O objeto é imutável depois de carregado, então pode ser lido por
 * várias threads ao mesmo tempo sem sincronização.
 */
public final class Mapa {

    public static final int N = AmbienteRemoto.DIMENSAO;

    private final boolean[][] obstaculo = new boolean[N][N];
    private final boolean[][] pedra = new boolean[N][N];
    private final Pose inicio;
    private final int celulasLivres;
    private final int totalPedras;

    public Mapa(Path arquivo) throws IOException {
        List<String[]> linhas = new ArrayList<String[]>();
        for (String linha : Files.readAllLines(arquivo, StandardCharsets.UTF_8)) {
            linha = linha.trim();
            if (linha.isEmpty() || linha.startsWith("//")) continue;   // comentário
            linhas.add(linha.split("\\s+"));
        }
        if (linhas.size() != N) throw new IOException("O mapa deve ter " + N + " linhas");

        Pose origem = null;
        int livres = 0, pedras = 0;
        for (int l = 0; l < N; l++) {
            String[] celulas = linhas.get(l);
            if (celulas.length != N) throw new IOException("A linha " + l + " deve ter " + N + " colunas");
            for (int c = 0; c < N; c++) {
                char simbolo = celulas[c].charAt(0);
                switch (simbolo) {
                    case '#': obstaculo[l][c] = true; break;
                    case 'P': pedra[l][c] = true; pedras++; livres++; break;
                    case 'R':
                        if (origem != null) throw new IOException("Mais de uma posição inicial R");
                        origem = new Pose(l, c, Direcao.NORTE);
                        livres++;
                        break;
                    case '.': livres++; break;
                    default: throw new IOException("Símbolo inválido '" + simbolo + "' em (" + l + "," + c + ")");
                }
            }
        }
        if (origem == null) throw new IOException("Falta a posição inicial R");
        this.inicio = origem;
        this.celulasLivres = livres;
        this.totalPedras = pedras;
        if (contarAlcancaveis() != livres) {
            throw new IOException("O mapa tem células livres inalcançáveis a partir de R");
        }
    }

    /** Borda da matriz e obstáculos se comportam da mesma forma. */
    public boolean bloqueada(int linha, int coluna) {
        return linha < 0 || linha >= N || coluna < 0 || coluna >= N || obstaculo[linha][coluna];
    }

    public boolean temPedraInicial(int linha, int coluna) { return pedra[linha][coluna]; }
    public Pose inicio() { return inicio; }
    public int celulasLivres() { return celulasLivres; }
    public int totalPedras() { return totalPedras; }

    /** Busca em largura a partir de R: garante que a cobertura de 100% é possível. */
    private int contarAlcancaveis() {
        boolean[][] visto = new boolean[N][N];
        Queue<int[]> fila = new ArrayDeque<int[]>();
        fila.add(new int[]{inicio.linha, inicio.coluna});
        visto[inicio.linha][inicio.coluna] = true;
        int total = 0;
        while (!fila.isEmpty()) {
            int[] p = fila.remove();
            total++;
            for (Direcao d : Direcao.values()) {
                int l = p[0] + d.dLinha, c = p[1] + d.dColuna;
                if (!bloqueada(l, c) && !visto[l][c]) {
                    visto[l][c] = true;
                    fila.add(new int[]{l, c});
                }
            }
        }
        return total;
    }
}
