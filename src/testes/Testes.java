package testes;

import ambiente.Mapa;
import ambiente.ServicoAmbiente;
import comum.Acao;
import comum.AmbienteRemoto;
import comum.EventoRobo;
import comum.LeituraSensores;
import comum.MarcadoresSomaticos;
import comum.MemoriaSomaticaRemota;
import comum.MonitorRemoto;
import comum.Pose;
import comum.RelatorioEpisodio;
import comum.ResultadoAcao;
import memoria.ServicoMemoria;
import robo.Cerebro;
import robo.Corpo;
import robo.Emocao;
import robo.MemoriaLocais;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Testes automáticos sem bibliotecas externas.
 * Rodar (na pasta do projeto, depois de compilar):  java -cp bin testes.Testes
 * Confere o exemplo numérico do enunciado, as regras do ambiente, as sessões,
 * a concorrência, o callback por RMI real e a persistência dos marcadores.
 */
public final class Testes {

    private static int aprovados = 0;
    private static final List<String> falhas = new ArrayList<String>();

    public static void main(String[] args) throws Exception {
        Path mapaA = Paths.get(args.length > 0 ? args[0] : "mapas/ambienteA.txt");

        exemploNumericoDoEnunciado();
        softmaxDoEnunciado();
        recolherPedraExercicio2();
        emocoesTemEfeitosDistintos();
        angustiaComEnergiaBaixa();
        aprendizadoSemRegraInata();
        regrasDoAmbiente(mapaA);
        sessoesIndependentes(mapaA);
        concorrenciaNaMesmaSessao(mapaA);
        memoriaDeLocais();
        callbackPorRmi(mapaA);
        persistenciaDosMarcadores();

        System.out.println();
        if (falhas.isEmpty()) {
            System.out.println("APROVADO: " + aprovados + " verificações");
            System.exit(0);
        } else {
            System.out.println("REPROVADO: " + falhas.size() + " falha(s) de " + (aprovados + falhas.size()));
            for (String f : falhas) System.out.println("  - " + f);
            System.exit(1);
        }
    }

    // ----------------------------------------------------------- corpo

    /** Seção 7.4: corpo E=80, I=100, T=40 e os três desfechos. */
    static void exemploNumericoDoEnunciado() {
        Corpo c = corpo(80, 100, 40);
        verificar("impulso inicial 0,60", perto(c.impulso(), 0.60));

        c = corpo(80, 100, 40);
        c.sentir(Acao.FRENTE, new ResultadoAcao(true, false, false, false, ""), true);
        verificar("célula nova: r = +0,29 e ALEGRIA", perto(c.recompensa(), 0.29) && c.emocao() == Emocao.ALEGRIA);

        c = corpo(80, 100, 40);
        c.sentir(Acao.FRENTE, new ResultadoAcao(true, false, false, false, ""), false);
        verificar("célula visitada: r = -0,11 e TEDIO", perto(c.recompensa(), -0.11) && c.emocao() == Emocao.TEDIO);

        c = corpo(80, 100, 40);
        c.sentir(Acao.FRENTE, new ResultadoAcao(false, true, false, false, ""), false);
        verificar("colisão: r = -0,395 e MEDO", perto(c.recompensa(), -0.395) && c.emocao() == Emocao.MEDO);

        // Atualização TD com marcador zerado: 0 + 0,5 (-0,395 + 0,9*0 - 0) = -0,1975
        Cerebro cerebro = new Cerebro(null, 1);
        cerebro.aprender("s", Acao.FRENTE, -0.395, "s2", false);
        verificar("marcador após a colisão = -0,1975", perto(cerebro.marcadores().valores("s")[0], -0.1975));
    }

    /** Tabela da Seção 7.4: M = (0,003; 0,435; 0,007; 0,039). */
    static void softmaxDoEnunciado() {
        double[] m = {0.003, 0.435, 0.007, 0.039};
        double[] calma = Cerebro.probabilidades(m, 0.10);
        double[] tedio = Cerebro.probabilidades(m, 0.30);
        verificar("softmax calma (0,013; 0,956; 0,013; 0,018)",
                perto3(calma, new double[]{0.013, 0.956, 0.013, 0.018}));
        verificar("softmax tédio (0,136; 0,573; 0,138; 0,153)",
                perto3(tedio, new double[]{0.136, 0.573, 0.138, 0.153}));
    }

    /** Exercício 2: E=70, I=90, T=20, recolher pedra (custa 1 de energia). */
    static void recolherPedraExercicio2() {
        Corpo c = corpo(70, 90, 20);
        double antes = c.impulso();
        c.sentir(Acao.RECOLHER, new ResultadoAcao(false, false, true, false, ""), false);
        verificar(String.format(Locale.ROOT, "exercício 2: D antes 0,65; recompensa %.2f", c.recompensa()),
                perto(antes, 0.65) && perto(c.recompensa(), 0.17) && c.energia() == 84 && c.integridade() == 92);
    }

    static void emocoesTemEfeitosDistintos() {
        Set<String> efeitos = new HashSet<String>();
        for (Emocao e : Emocao.values()) efeitos.add(e.temperatura + "/" + e.usaMemoria);
        verificar("as 5 emoções têm efeitos diferentes no comportamento", efeitos.size() == Emocao.values().length);
    }

    static void angustiaComEnergiaBaixa() {
        Corpo c = corpo(20, 100, 0);
        c.sentir(Acao.FRENTE, new ResultadoAcao(true, false, false, false, ""), false);
        verificar("energia < 25 dispara ANGUSTIA", c.emocao() == Emocao.ANGUSTIA);
    }

    /** Com a tabela zerada, avançar contra a parede é tão provável quanto as outras ações. */
    static void aprendizadoSemRegraInata() {
        double[] p = Cerebro.probabilidades(new double[4], 0.05);
        verificar("tabela zerada: as 4 ações com probabilidade 0,25", perto3(p, new double[]{0.25, 0.25, 0.25, 0.25}));
    }

    // -------------------------------------------------------- ambiente

    static void regrasDoAmbiente(Path mapaA) throws Exception {
        ServicoAmbiente amb = new ServicoAmbiente(new Mapa(mapaA), "A", 0);
        try {
            Pose p = amb.iniciarEpisodio("t", 1);
            verificar("pose inicial (0,0) voltado ao NORTE", p.linha == 0 && p.coluna == 0 && p.orientacao.name().equals("NORTE"));
            LeituraSensores s = amb.lerSensores("t");
            // Em (0,0) voltado ao norte: frente e esquerda são borda; direita (0,1) e atrás (1,0) livres.
            verificar("sensores relativos em (0,0)N", s.frente && s.esquerda && !s.direita && !s.tras && !s.pedra);

            ResultadoAcao r = amb.executar("t", Acao.ESQUERDA);
            verificar("colisão: fica na célula e conta colisão", r.colidiu && !r.moveu);
            verificar("após colidir à esquerda, fica voltado a OESTE (frente bloqueada, atrás livre)",
                    amb.lerSensores("t").frente && !amb.lerSensores("t").tras);

            amb.executar("t", Acao.TRAS);            // vai para (0,1) voltado a LESTE
            amb.executar("t", Acao.FRENTE);          // (0,2)
            amb.executar("t", Acao.DIREITA);         // (1,2) voltado a SUL
            amb.executar("t", Acao.ESQUERDA);        // (1,3) voltado a LESTE: tem pedra
            verificar("sensor P detecta a pedra em (1,3)", amb.lerSensores("t").pedra);
            verificar("RECOLHER recolhe a pedra", amb.executar("t", Acao.RECOLHER).pedraRecolhida);
            verificar("a pedra não pode ser recolhida duas vezes", !amb.executar("t", Acao.RECOLHER).pedraRecolhida);

            RelatorioEpisodio rel = amb.encerrarEpisodio("t");
            verificar("relatório do servidor: 7 passos, 1 colisão, 5 células, 1 pedra, 29 livres",
                    rel.passos == 7 && rel.colisoes == 1 && rel.celulasVisitadas == 5
                            && rel.pedrasRecolhidas == 1 && rel.celulasLivres == 29 && rel.pedrasTotal == 5);

            amb.iniciarEpisodio("t", 2);
            ResultadoAcao ultimo = null;
            for (int i = 0; i < 405; i++) ultimo = amb.executar("t", Acao.RECOLHER);
            verificar("limite de 400 passos", amb.encerrarEpisodio("t").passos == 400 && ultimo.limiteAtingido);
        } finally {
            UnicastRemoteObject.unexportObject(amb, true);
        }
    }

    static void sessoesIndependentes(Path mapaA) throws Exception {
        ServicoAmbiente amb = new ServicoAmbiente(new Mapa(mapaA), "A", 0);
        try {
            amb.iniciarEpisodio("r1", 1);
            amb.iniciarEpisodio("r2", 1);
            amb.executar("r1", Acao.DIREITA);
            amb.executar("r1", Acao.FRENTE);
            RelatorioEpisodio a = amb.encerrarEpisodio("r1");
            RelatorioEpisodio b = amb.encerrarEpisodio("r2");
            verificar("sessões independentes: r1 andou, r2 parado", a.passos == 2 && b.passos == 0 && b.celulasVisitadas == 1);
        } finally {
            UnicastRemoteObject.unexportObject(amb, true);
        }
    }

    /** 8 threads disparam 100 ações cada no mesmo robô: o servidor aceita exatamente 400. */
    static void concorrenciaNaMesmaSessao(Path mapaA) throws Exception {
        final ServicoAmbiente amb = new ServicoAmbiente(new Mapa(mapaA), "A", 0);
        try {
            amb.iniciarEpisodio("c", 1);
            final AtomicInteger aceitas = new AtomicInteger();
            List<Thread> threads = new ArrayList<Thread>();
            for (int t = 0; t < 8; t++) {
                Thread th = new Thread(() -> {
                    for (int i = 0; i < 100; i++) {
                        try {
                            ResultadoAcao r = amb.executar("c", i % 2 == 0 ? Acao.DIREITA : Acao.ESQUERDA);
                            if (!r.mensagem.startsWith("episódio encerrado")) aceitas.incrementAndGet();
                        } catch (RemoteException e) { throw new RuntimeException(e); }
                    }
                });
                threads.add(th);
                th.start();
            }
            for (Thread th : threads) th.join();
            verificar("concorrência: 800 tentativas, exatamente 400 aceitas",
                    aceitas.get() == 400 && amb.encerrarEpisodio("c").passos == 400);
        } finally {
            UnicastRemoteObject.unexportObject(amb, true);
        }
    }

    // ----------------------------------------------------------- robô

    static void memoriaDeLocais() {
        MemoriaLocais m = new MemoriaLocais(new Pose(0, 0, comum.Direcao.NORTE));
        LeituraSensores s = new LeituraSensores(true, false, true, false, false);
        m.observar(s);
        verificar("situação egocêntrica em (0,0)N", m.situacao(s).equals("F=B D=N E=B A=N"));
        boolean nova = m.atualizar(Acao.DIREITA, new ResultadoAcao(true, false, false, false, ""));
        verificar("odometria: DIREITA leva a (0,1) voltado a LESTE",
                nova && m.pose().linha == 0 && m.pose().coluna == 1 && m.pose().orientacao.name().equals("LESTE"));
        m.observar(new LeituraSensores(false, true, true, false, false));   // frente (0,2) livre, atrás (0,0)
        verificar("deliberação: o caminho até a célula nova é seguir em frente", m.passoAteCelulaNova() == Acao.FRENTE);
        m.atualizar(Acao.TRAS, new ResultadoAcao(true, false, false, false, ""));
        verificar("odometria conta revisita", m.revisitas() == 1);
    }

    // ----------------------------------------------------------- RMI

    /** Callback por RMI real: monitor lento, monitor que falha e monitor normal. */
    static void callbackPorRmi(Path mapaA) throws Exception {
        int porta = 23950;
        Registry reg = LocateRegistry.createRegistry(porta);
        ServicoAmbiente amb = new ServicoAmbiente(new Mapa(mapaA), "A", 0);
        reg.rebind(AmbienteRemoto.NOME_PADRAO, amb);

        final AtomicInteger recebidosRapido = new AtomicInteger();
        final AtomicInteger chamadasFalho = new AtomicInteger();
        MonitorRemoto rapido = e -> recebidosRapido.incrementAndGet();
        MonitorRemoto lento = e -> { try { Thread.sleep(10000); } catch (InterruptedException ignorada) { } };
        MonitorRemoto falho = e -> { chamadasFalho.incrementAndGet(); throw new RemoteException("caí"); };
        MonitorRemoto[] stubs = new MonitorRemoto[3];
        MonitorRemoto[] objetos = {rapido, lento, falho};
        try {
            AmbienteRemoto remoto = (AmbienteRemoto) LocateRegistry.getRegistry("localhost", porta).lookup(AmbienteRemoto.NOME_PADRAO);
            for (int i = 0; i < 3; i++) {
                stubs[i] = (MonitorRemoto) UnicastRemoteObject.exportObject(objetos[i], 0);
                remoto.registrarMonitor(stubs[i]);
            }
            long inicio = System.currentTimeMillis();
            remoto.iniciarEpisodio("cb", 1);
            for (int i = 0; i < 50; i++) remoto.executar("cb", i % 2 == 0 ? Acao.DIREITA : Acao.TRAS);
            remoto.encerrarEpisodio("cb");
            long duracao = System.currentTimeMillis() - inicio;
            Thread.sleep(1500);
            verificar("callback não bloqueante: 52 chamadas em " + duracao + " ms com um monitor de 10 s", duracao < 3000);
            verificar("monitor normal recebeu os 52 eventos", recebidosRapido.get() == 52);
            verificar("monitor com falha foi removido após o primeiro erro", chamadasFalho.get() == 1);
            Thread.sleep(3000);
            int antes = recebidosRapido.get();
            remoto.iniciarEpisodio("cb", 2);
            Thread.sleep(500);
            verificar("monitor travado foi removido e o normal segue recebendo", recebidosRapido.get() == antes + 1);
        } finally {
            for (MonitorRemoto o : objetos) try { UnicastRemoteObject.unexportObject(o, true); } catch (Exception ignorada) { }
            UnicastRemoteObject.unexportObject(amb, true);
            UnicastRemoteObject.unexportObject(reg, true);
        }
    }

    static void persistenciaDosMarcadores() throws Exception {
        Path pasta = Files.createTempDirectory("memoria-teste");
        ServicoMemoria mem = new ServicoMemoria(pasta, 0);
        try {
            MarcadoresSomaticos m = new MarcadoresSomaticos("EGO");
            m.valores("F=B D=N E=V A=V")[0] = -0.4;
            m.ambienteOrigem = "A";
            m.episodiosTreino = 30;
            mem.salvar("treinoA", m);
            mem.salvar("../fora", m);
            verificar("chave com '../' não escreve fora da pasta",
                    Files.list(pasta.getParent()).noneMatch(x -> x.getFileName().toString().startsWith("fora")));
            verificar("carregar chave inexistente devolve null", mem.carregar("nao-existe") == null);

            ServicoMemoria outraInstancia = new ServicoMemoria(pasta, 0);   // simula reinício do servidor
            MarcadoresSomaticos lido = outraInstancia.carregar("treinoA");
            verificar("marcadores sobrevivem ao reinício do servidor",
                    lido != null && lido.valores("F=B D=N E=V A=V")[0] == -0.4 && lido.episodiosTreino == 30
                            && "A".equals(lido.ambienteOrigem));
            List<String> chaves = outraInstancia.listar();
            verificar("listar devolve as chaves salvas", chaves.contains("treinoA") && chaves.contains("../fora"));
            UnicastRemoteObject.unexportObject(outraInstancia, true);
        } finally {
            UnicastRemoteObject.unexportObject(mem, true);
        }
    }

    // ------------------------------------------------------- auxiliares

    private static Corpo corpo(double e, double i, double t) {
        return Corpo.comEstado(e, i, t);
    }

    private static boolean perto(double a, double b) {
        return Math.abs(a - b) < 1e-9 || Math.abs(a - b) < 0.0005;
    }

    private static boolean perto3(double[] a, double[] b) {
        for (int i = 0; i < a.length; i++) if (Math.abs(a[i] - b[i]) > 0.0015) return false;
        return true;
    }

    private static void verificar(String descricao, boolean ok) {
        System.out.println((ok ? "  ok    " : "  FALHA ") + descricao);
        if (ok) aprovados++; else falhas.add(descricao);
    }
}
