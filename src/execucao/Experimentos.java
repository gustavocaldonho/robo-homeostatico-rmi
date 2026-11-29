package execucao;

import util.Parametros;

import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Protocolo experimental da Seção 8 do enunciado, de ponta a ponta,
 * sempre com os quatro processos em JVMs separadas e comunicação por RMI.
 *
 *  1. Treino: N sementes x 30 episódios no ambiente A; os marcadores de cada
 *     semente são salvos no ServidorMemoria (chave treinoA-sN).
 *  2. O ServidorMemoria é DERRUBADO e reiniciado (prova da persistência em disco).
 *  3. Ambientes diferentes (B e C): para cada semente, um robô ingênuo e um
 *     robô que carrega os marcadores de A, 10 episódios cada; o 1º episódio é
 *     a comparação pedida no enunciado.
 *
 * Saída: resultados/*.csv, tabelas de marcadores e logs dos monitores.
 * Opções: --sementes N (padrão 10), --episodios N (padrão 30), --porta P (padrão 1099).
 */
public final class Experimentos {

    public static void main(String[] args) throws Exception {
        Parametros p = new Parametros(args);
        int sementes = p.inteiro("sementes", 10);
        int episodios = p.inteiro("episodios", 30);
        int episodiosTransferencia = p.inteiro("episodios-transferencia", 10);
        String porta = String.valueOf(p.inteiro("porta", 1099));
        Path pasta = Paths.get(p.texto("saida", "resultados"));
        Files.createDirectories(pasta.resolve("treino"));
        Files.createDirectories(pasta.resolve("transferencia"));
        PrintStream out = System.out;

        List<Processo> servidores = new ArrayList<Processo>();
        Processo memoria = null;
        try {
            Processo ambA = Processo.iniciar("ambienteA", "Aguardando", out, "ambiente.ServidorAmbiente",
                    "--mapa", "mapas/ambienteA.txt", "--nome", "Ambiente", "--porta", porta);
            servidores.add(ambA);
            ambA.aguardarPronto(20);

            memoria = iniciarMemoria(out, porta);

            Processo monA = Processo.iniciar("monitorA", "registrado", out, "monitor.Monitor",
                    "--nome", "Ambiente", "--porta", porta, "--log", pasta.resolve("monitor_A.log").toString());
            servidores.add(monA);
            monA.aguardarPronto(20);

            // ---------------------------------------------------- 1. treino
            for (int s = 1; s <= sementes; s++) {
                out.println("[EXPERIMENTOS] treino no A, semente " + s);
                rodarRobo(out, porta, "Ambiente", "treino-s" + s, String.valueOf(episodios), s,
                        "treino", null, "treinoA-s" + s, pasta.resolve("treino/treino_A_s" + s + ".csv"));
            }
            monA.encerrar();

            // ------------------------------------- 2. reinício da memória
            out.println("[EXPERIMENTOS] derrubando e reiniciando o ServidorMemoria (persistência em disco)");
            memoria.encerrar();
            memoria = iniciarMemoria(out, porta);

            // ---------------------------------- 3. ambientes diferentes
            String[][] outros = {{"B", "mapas/ambienteB.txt"}, {"C", "mapas/ambienteC.txt"}};
            for (String[] amb : outros) {
                String nome = "Ambiente" + amb[0];
                Processo servidor = Processo.iniciar(nome, "Aguardando", out, "ambiente.ServidorAmbiente",
                        "--mapa", amb[1], "--nome", nome, "--porta", porta);
                servidores.add(servidor);
                servidor.aguardarPronto(20);
                Processo mon = Processo.iniciar("monitor" + amb[0], "registrado", out, "monitor.Monitor",
                        "--nome", nome, "--porta", porta, "--log", pasta.resolve("monitor_" + amb[0] + ".log").toString());
                servidores.add(mon);
                mon.aguardarPronto(20);

                for (int s = 1; s <= sementes; s++) {
                    out.println("[EXPERIMENTOS] ambiente " + amb[0] + ", semente " + s + ": ingênuo e transferido");
                    rodarRobo(out, porta, nome, "ingenuo-" + amb[0] + "-s" + s, String.valueOf(episodiosTransferencia),
                            s, "ingenuo", null, null,
                            pasta.resolve("transferencia/ingenuo_" + amb[0] + "_s" + s + ".csv"));
                    rodarRobo(out, porta, nome, "transferido-" + amb[0] + "-s" + s, String.valueOf(episodiosTransferencia),
                            s, "transferido", "treinoA-s" + s, null,
                            pasta.resolve("transferencia/transferido_" + amb[0] + "_s" + s + ".csv"));
                }
            }
            out.println("[EXPERIMENTOS] concluído. Resultados em " + pasta.toAbsolutePath());
        } finally {
            for (Processo proc : servidores) proc.encerrar();
            if (memoria != null) memoria.encerrar();
        }
    }

    private static Processo iniciarMemoria(PrintStream out, String porta) throws Exception {
        Processo memoria = Processo.iniciar("memoria", "registrado", out, "memoria.ServidorMemoria",
                "--pasta", "dados/memoria", "--porta", porta);
        memoria.aguardarPronto(20);
        return memoria;
    }

    private static void rodarRobo(PrintStream out, String porta, String nome, String id, String episodios, int semente,
                                  String condicao, String carregar, String salvar, Path csv) throws Exception {
        List<String> a = new ArrayList<String>();
        String[] base = {"--nome", nome, "--porta", porta, "--id", id, "--episodios", episodios,
                "--semente", String.valueOf(semente), "--condicao", condicao, "--csv", csv.toString()};
        for (String x : base) a.add(x);
        if (carregar != null) { a.add("--carregar"); a.add(carregar); }
        if (salvar != null) { a.add("--salvar"); a.add(salvar); }
        int codigo = Processo.iniciar(id, null, null, "robo.Robo", a.toArray(new String[0])).aguardarFim();
        if (codigo != 0) throw new IllegalStateException("robô " + id + " terminou com código " + codigo);
    }
}
