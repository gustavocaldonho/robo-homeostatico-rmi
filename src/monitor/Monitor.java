package monitor;

import comum.AmbienteRemoto;
import comum.EstadoInterno;
import comum.EventoRobo;
import comum.MonitorRemoto;
import util.Parametros;

import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.rmi.registry.LocateRegistry;
import java.rmi.server.UnicastRemoteObject;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Processo 3 de 4: monitor.
 *
 * É ao mesmo tempo CLIENTE (faz lookup do ambiente e chama registrarMonitor)
 * e SERVIDOR RMI (exporta este objeto, cujo método notificar() o ambiente
 * chama a cada evento: callback). Só imprime texto: eventos e tabelas.
 *
 * Exemplo:
 *   java -Djava.rmi.server.hostname=192.168.0.12 -cp bin monitor.Monitor
 *        --host 192.168.0.10 --porta 1099 --nome Ambiente
 */
public final class Monitor implements MonitorRemoto {

    private final PrintWriter saida;
    private final boolean detalhado;

    /** Última ação executada por robô, para juntar ação e emoção na mesma linha. */
    private final Map<String, String> ultimaAcao = new HashMap<String, String>();
    /** Contagem de emoções no episódio corrente, por robô. */
    private final Map<String, Map<String, Integer>> emocoesEpisodio = new HashMap<String, Map<String, Integer>>();

    public Monitor(PrintWriter saida, boolean detalhado) {
        this.saida = saida;
        this.detalhado = detalhado;
    }

    /** Callback RMI. synchronized: pode ser chamado por várias threads (vários ambientes). */
    @Override
    public synchronized void notificar(EventoRobo e) {
        String cabecalho = String.format(Locale.ROOT, "[%s|%s|ep%02d|p%03d]", e.idRobo, e.ambiente, e.episodio, e.passo);
        switch (e.tipo) {
            case INICIO_EPISODIO:
                emocoesEpisodio.put(e.idRobo, new LinkedHashMap<String, Integer>());
                imprimir("");
                imprimir(cabecalho + " ===== INÍCIO DO EPISÓDIO: " + e.descricao + " =====");
                break;
            case MOVIMENTO:
            case COLISAO:
            case PEDRA:
                ultimaAcao.put(e.idRobo, rotulo(e.tipo) + " " + e.descricao);
                if (detalhado) imprimir(cabecalho + " " + e.tipo + " " + e.descricao);
                break;
            case ESTADO:
                imprimirEstado(cabecalho, e);
                break;
            case FIM_EPISODIO:
                imprimir(cabecalho + " ===== FIM DO EPISÓDIO: " + e.descricao + " =====");
                imprimirTabelaEmocoes(e.idRobo);
                break;
            default:
                imprimir(cabecalho + " " + e.tipo + " " + e.descricao);
        }
        saida.flush();
    }

    private void imprimirEstado(String cabecalho, EventoRobo e) {
        EstadoInterno est = e.estado;
        if (est == null) return;
        String acao = ultimaAcao.remove(e.idRobo);
        Map<String, Integer> contagem = emocoesEpisodio.get(e.idRobo);
        if (contagem != null) {
            Integer atual = contagem.get(est.emocao);
            contagem.put(est.emocao, atual == null ? 1 : atual + 1);
        }
        StringBuilder vars = new StringBuilder();
        for (Map.Entry<String, Double> v : est.variaveis.entrySet()) {
            vars.append(String.format(Locale.ROOT, "%s=%.0f ", v.getKey(), v.getValue()));
        }
        imprimir(String.format(Locale.ROOT, "%s %-48s | %s| emoção=%-8s bem-estar=%+.3f r=%+.3f",
                cabecalho, acao == null ? "" : acao, vars, est.emocao, est.bemEstar, est.recompensa));
    }

    private void imprimirTabelaEmocoes(String idRobo) {
        Map<String, Integer> contagem = emocoesEpisodio.remove(idRobo);
        if (contagem == null || contagem.isEmpty()) return;
        int total = 0;
        for (int n : contagem.values()) total += n;
        imprimir("    Emoção     Passos   %");
        for (Map.Entry<String, Integer> item : contagem.entrySet()) {
            imprimir(String.format(Locale.ROOT, "    %-10s %6d  %5.1f", item.getKey(), item.getValue(),
                    100.0 * item.getValue() / total));
        }
    }

    private static String rotulo(EventoRobo.Tipo tipo) {
        switch (tipo) {
            case COLISAO: return "[COLISÃO]";
            case PEDRA: return "[PEDRA]";
            default: return "";
        }
    }

    private void imprimir(String linha) {
        saida.println(linha);
    }

    // ------------------------------------------------------------------

    public static void main(String[] args) throws Exception {
        Parametros p = new Parametros(args);
        util.Encerramento.configurar(p);
        String host = p.texto("host", "localhost");
        int porta = p.inteiro("porta", 1099);
        String nome = p.texto("nome", AmbienteRemoto.NOME_PADRAO);
        int portaObjeto = p.inteiro("porta-objeto", 0);

        PrintWriter saida = p.tem("log")
                ? new PrintWriter(new OutputStreamWriter(new FileOutputStream(p.texto("log", "monitor.log")), StandardCharsets.UTF_8))
                : new PrintWriter(System.out, true);

        AmbienteRemoto ambiente = (AmbienteRemoto) LocateRegistry.getRegistry(host, porta).lookup(nome);
        Monitor monitor = new Monitor(saida, p.logico("detalhado", false));

        // Exporta o objeto ANTES de se registrar; senão o ambiente não conseguiria chamá-lo.
        MonitorRemoto stub = (MonitorRemoto) UnicastRemoteObject.exportObject(monitor, portaObjeto);
        ambiente.registrarMonitor(stub);
        System.out.println("[MONITOR] registrado no ambiente '" + ambiente.nome() + "' (" + host + ":" + porta + ")");

        // Ao encerrar (Ctrl+C), sai da lista do ambiente.
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try { ambiente.removerMonitor(stub); } catch (Exception ignorada) { }
            saida.flush();
        }));
    }
}
