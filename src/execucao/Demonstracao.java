package execucao;

import util.Parametros;

import java.io.PrintStream;

/**
 * Demonstração completa (classe principal do projeto no NetBeans: botão Run).
 *
 * Sobe os QUATRO processos, cada um em sua própria JVM, e mostra tudo no console:
 *   1. ServidorAmbiente (mapa A)       [AMBIENTE]
 *   2. ServidorMemoria                 [MEMORIA]
 *   3. Monitor (callback do ambiente)  linhas com emoção, bem-estar e recompensa
 *   4. Robo: treina alguns episódios no ambiente A e salva os marcadores
 * Depois sobe o ambiente B e compara, no primeiro episódio em B, um robô
 * ingênuo (marcadores zerados) com um robô que carrega o que aprendeu em A.
 *
 * Cada processo também pode ser iniciado à mão, em máquinas diferentes
 * (ver README.md). Opções: --episodios N (padrão 5), --pausa ms (padrão 40),
 * --porta P (padrão 1099).
 */
public final class Demonstracao {

    public static void main(String[] args) throws Exception {
        Parametros p = new Parametros(args);
        String porta = String.valueOf(p.inteiro("porta", 1099));
        String episodios = String.valueOf(p.inteiro("episodios", 5));
        String pausa = String.valueOf(p.inteiro("pausa", 40));
        PrintStream out = System.out;

        titulo(out, "ROBÔ HOMEOSTÁTICO DISTRIBUÍDO COM JAVA RMI - DEMONSTRAÇÃO");
        out.println("4 processos (4 JVMs) conversando por RMI no Registry da porta " + porta + ".");
        out.println();

        Processo ambienteA = null, memoria = null, monitor = null, ambienteB = null;
        try {
            ambienteA = Processo.iniciar("ambienteA", "Aguardando", out, "ambiente.ServidorAmbiente",
                    "--mapa", "mapas/ambienteA.txt", "--nome", "Ambiente", "--porta", porta);
            ambienteA.aguardarPronto(20);

            memoria = Processo.iniciar("memoria", "registrado", out, "memoria.ServidorMemoria",
                    "--pasta", "dados/memoria-demo", "--porta", porta);
            memoria.aguardarPronto(20);

            monitor = Processo.iniciar("monitor", "registrado", out, "monitor.Monitor",
                    "--nome", "Ambiente", "--porta", porta);
            monitor.aguardarPronto(20);

            titulo(out, "FASE 1 - TREINO NO AMBIENTE A (" + episodios + " episódios)");
            out.println("Cada linha do monitor: ação | corpo (E, I, T) | emoção | bem-estar | recompensa.");
            Processo robo = Processo.iniciar("robo", null, out, "robo.Robo",
                    "--nome", "Ambiente", "--porta", porta, "--id", "robo-demo",
                    "--episodios", episodios, "--semente", "7", "--pausa", pausa,
                    "--salvar", "demo-treinoA", "--csv", "resultados/demo/treino_A.csv");
            robo.aguardarFim();
            Thread.sleep(500);                       // deixa o monitor terminar de imprimir
            monitor.encerrar();

            titulo(out, "FASE 2 - PRIMEIRO EPISÓDIO NUM AMBIENTE DIFERENTE (B)");
            ambienteB = Processo.iniciar("ambienteB", "Aguardando", out, "ambiente.ServidorAmbiente",
                    "--mapa", "mapas/ambienteB.txt", "--nome", "AmbienteB", "--porta", porta);
            ambienteB.aguardarPronto(20);

            out.println();
            out.println(">>> Robô INGÊNUO (marcadores zerados):");
            Processo.iniciar("ingenuo", null, out, "robo.Robo", "--nome", "AmbienteB", "--porta", porta,
                    "--id", "robo-ingenuo", "--episodios", "1", "--semente", "7", "--condicao", "ingenuo",
                    "--csv", "resultados/demo/ingenuo_B.csv").aguardarFim();

            out.println();
            out.println(">>> Robô que CARREGA do ServidorMemoria o que aprendeu em A:");
            Processo.iniciar("transferido", null, out, "robo.Robo", "--nome", "AmbienteB", "--porta", porta,
                    "--id", "robo-transferido", "--episodios", "1", "--semente", "7",
                    "--carregar", "demo-treinoA", "--csv", "resultados/demo/transferido_B.csv").aguardarFim();

            titulo(out, "FIM DA DEMONSTRAÇÃO");
            out.println("CSVs em resultados/demo/. Para o protocolo completo (sementes e ambientes B e C),");
            out.println("execute a classe execucao.Experimentos.");
        } finally {
            for (Processo proc : new Processo[]{monitor, ambienteB, memoria, ambienteA}) {
                if (proc != null) proc.encerrar();
            }
        }
    }

    private static void titulo(PrintStream out, String texto) {
        out.println();
        out.println("==========================================================================");
        out.println("  " + texto);
        out.println("==========================================================================");
    }
}
