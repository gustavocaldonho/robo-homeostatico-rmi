package robo;

import comum.Acao;
import comum.AmbienteRemoto;
import comum.LeituraSensores;
import comum.MarcadoresSomaticos;
import comum.MemoriaSomaticaRemota;
import comum.Pose;
import comum.RelatorioEpisodio;
import comum.ResultadoAcao;
import util.Parametros;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.rmi.registry.LocateRegistry;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Processo 2 de 4: o robô (cliente RMI).
 *
 * Toda informação sobre o mundo chega pelos métodos do contrato
 * (iniciarEpisodio, lerSensores, executar, encerrarEpisodio). O robô não lê
 * o arquivo do mapa nem acessa o estado do servidor.
 *
 * Exemplos:
 *   treino:  java -cp bin robo.Robo --host 192.168.0.10 --nome Ambiente --id grupo1
 *                 --episodios 30 --semente 1 --memoria-host 192.168.0.11 --salvar treinoA-s1
 *   outro ambiente, com o que aprendeu:
 *            java -cp bin robo.Robo --host 192.168.0.10 --id grupo1 --episodios 1 --carregar treinoA-s1
 */
public final class Robo {

    private final AmbienteRemoto ambiente;
    private final String id;
    private final Cerebro cerebro;
    private final long pausaMs;

    public Robo(AmbienteRemoto ambiente, String id, Cerebro cerebro, long pausaMs) {
        this.ambiente = ambiente;
        this.id = id;
        this.cerebro = cerebro;
        this.pausaMs = pausaMs;
    }

    /** Resultado de um episódio: métricas do servidor + o que só o robô sabe. */
    public static final class Episodio {
        public RelatorioEpisodio relatorio;
        public int revisitas;
        public double energiaFinal, integridadeFinal;
        public String motivo;
        public final Map<Emocao, Integer> emocoes = new TreeMap<Emocao, Integer>();
        public int decisoesDeliberadas;
    }

    /** Ciclo de um episódio: perceber -> decidir -> agir -> sentir -> aprender -> publicar. */
    public Episodio executarEpisodio(int numero) throws Exception {
        Pose inicio = ambiente.iniciarEpisodio(id, numero);
        Corpo corpo = new Corpo();
        MemoriaLocais memoria = new MemoriaLocais(inicio);
        Episodio ep = new Episodio();

        LeituraSensores sensores = ambiente.lerSensores(id);
        memoria.observar(sensores);
        ResultadoAcao resultado;

        while (true) {
            String situacao = memoria.situacao(sensores);
            Acao acao = cerebro.decidir(sensores, memoria, corpo.emocao());
            if (cerebro.ultimaCamada() == Cerebro.Camada.DELIBERACAO) ep.decisoesDeliberadas++;

            resultado = ambiente.executar(id, acao);              // chamada remota: age no mundo
            boolean celulaNova = memoria.atualizar(acao, resultado);
            corpo.sentir(acao, resultado, celulaNova);             // sente a consequência no corpo

            sensores = ambiente.lerSensores(id);                  // nova percepção
            memoria.observar(sensores);

            boolean terminou = resultado.limiteAtingido || (memoria.explorada() && !sensores.pedra);
            cerebro.aprender(situacao, acao, corpo.recompensa(), memoria.situacao(sensores), terminou);

            ambiente.publicarEstado(id, corpo.retrato());         // repassado aos monitores
            Integer n = ep.emocoes.get(corpo.emocao());
            ep.emocoes.put(corpo.emocao(), n == null ? 1 : n + 1);

            if (terminou) break;
            if (pausaMs > 0) Thread.sleep(pausaMs);
        }

        ep.relatorio = ambiente.encerrarEpisodio(id);             // verdade do servidor
        ep.revisitas = memoria.revisitas();
        ep.energiaFinal = corpo.energia();
        ep.integridadeFinal = corpo.integridade();
        ep.motivo = resultado.limiteAtingido ? "LIMITE_DE_PASSOS" : "EXPLORACAO_CONCLUIDA";
        return ep;
    }

    // ------------------------------------------------------------------

    public static void main(String[] args) throws Exception {
        Parametros p = new Parametros(args);
        util.Encerramento.configurar(p);
        String host = p.texto("host", "localhost");
        int porta = p.inteiro("porta", 1099);
        String nome = p.texto("nome", AmbienteRemoto.NOME_PADRAO);
        String id = p.texto("id", "robo-grupo");
        int episodios = p.inteiro("episodios", 30);
        long semente = p.longo("semente", 1);
        long pausa = p.longo("pausa", 0);
        String condicao = p.texto("condicao", p.tem("carregar") ? "transferido" : "treino");

        AmbienteRemoto ambiente = (AmbienteRemoto) LocateRegistry.getRegistry(host, porta).lookup(nome);
        String nomeAmbiente = ambiente.nome();

        // O servidor de memória só é contatado se for preciso carregar ou salvar.
        MemoriaSomaticaRemota memoria = null;
        if (p.tem("carregar") || p.tem("salvar")) {
            memoria = (MemoriaSomaticaRemota) LocateRegistry
                    .getRegistry(p.texto("memoria-host", host), p.inteiro("memoria-porta", porta))
                    .lookup(p.texto("memoria-nome", MemoriaSomaticaRemota.NOME_PADRAO));
        }

        MarcadoresSomaticos carregados = null;
        if (p.tem("carregar")) {
            carregados = memoria.carregar(p.texto("carregar", ""));
            if (carregados == null) throw new IllegalStateException("Não há marcadores salvos com a chave " + p.texto("carregar", ""));
            System.out.println("[ROBO] marcadores carregados: " + carregados);
        }

        Cerebro cerebro = new Cerebro(carregados, semente);
        Robo robo = new Robo(ambiente, id, cerebro, pausa);
        System.out.println("[ROBO] '" + id + "' conectado ao ambiente " + nomeAmbiente + " (" + host + ":" + porta
                + "), " + episodios + " episódio(s), semente " + semente + ", condição " + condicao);

        Path csv = Paths.get(p.texto("csv", "resultados/" + id + ".csv"));
        criarPasta(csv);
        try (PrintWriter saida = new PrintWriter(Files.newBufferedWriter(csv, StandardCharsets.UTF_8))) {
            saida.println("ambiente,condicao,semente,episodio,passos,colisoes,cobertura_pct,celulas_visitadas,celulas_livres,"
                    + "pedras_recolhidas,pedras_total,revisitas,energia_final,integridade_final,motivo_termino,"
                    + "decisoes_deliberadas,passos_medo,passos_angustia,passos_alegria,passos_tedio,passos_calma");
            System.out.println("[ROBO] Ep  Passos Colisões Cobertura Pedras Revisitas Energia  Término");
            for (int e = 1; e <= episodios; e++) {
                Episodio ep = robo.executarEpisodio(e);
                RelatorioEpisodio r = ep.relatorio;
                saida.printf(Locale.ROOT, "%s,%s,%d,%d,%d,%d,%.2f,%d,%d,%d,%d,%d,%.0f,%.0f,%s,%d,%d,%d,%d,%d,%d%n",
                        nomeAmbiente, condicao, semente, r.episodio, r.passos, r.colisoes, r.cobertura(),
                        r.celulasVisitadas, r.celulasLivres, r.pedrasRecolhidas, r.pedrasTotal, ep.revisitas,
                        ep.energiaFinal, ep.integridadeFinal, ep.motivo, ep.decisoesDeliberadas,
                        cont(ep, Emocao.MEDO), cont(ep, Emocao.ANGUSTIA), cont(ep, Emocao.ALEGRIA),
                        cont(ep, Emocao.TEDIO), cont(ep, Emocao.CALMA));
                saida.flush();
                System.out.printf(Locale.ROOT, "[ROBO] %2d  %6d %8d %8.0f%% %4d/%d %9d %7.0f  %s%n",
                        r.episodio, r.passos, r.colisoes, r.cobertura(), r.pedrasRecolhidas, r.pedrasTotal,
                        ep.revisitas, ep.energiaFinal, ep.motivo);
            }
        }

        MarcadoresSomaticos aprendidos = cerebro.marcadores();
        aprendidos.episodiosTreino += episodios;
        if (carregados == null) aprendidos.ambienteOrigem = nomeAmbiente;
        if (p.tem("salvar")) {
            memoria.salvar(p.texto("salvar", ""), aprendidos);
            System.out.println("[ROBO] marcadores salvos no ServidorMemoria com a chave '" + p.texto("salvar", "") + "'");
        }
        exportarMarcadores(aprendidos, Paths.get(csv.toString().replaceFirst("\\.csv$", "") + "_marcadores.csv"));
        System.out.println("[ROBO] " + aprendidos + "; resultados em " + csv);
    }

    private static int cont(Episodio ep, Emocao e) {
        Integer n = ep.emocoes.get(e);
        return n == null ? 0 : n;
    }

    /** Tabela de marcadores em CSV (situação; valores de FRENTE, DIREITA, ESQUERDA, TRAS). */
    static void exportarMarcadores(MarcadoresSomaticos m, Path arquivo) throws IOException {
        criarPasta(arquivo);
        try (PrintWriter saida = new PrintWriter(Files.newBufferedWriter(arquivo, StandardCharsets.UTF_8))) {
            saida.println("situacao,FRENTE,DIREITA,ESQUERDA,TRAS");
            for (Map.Entry<String, double[]> item : new TreeMap<String, double[]>(m.tabela).entrySet()) {
                double[] v = item.getValue();
                saida.printf(Locale.ROOT, "%s,%.4f,%.4f,%.4f,%.4f%n", item.getKey(), v[0], v[1], v[2], v[3]);
            }
        }
    }

    private static void criarPasta(Path arquivo) throws IOException {
        Path pai = arquivo.toAbsolutePath().getParent();
        if (pai != null) Files.createDirectories(pai);
    }
}
