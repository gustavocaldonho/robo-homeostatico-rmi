package ambiente;

import comum.EventoRobo;
import comum.MonitorRemoto;

import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Entrega assíncrona dos eventos aos monitores (callback RMI).
 *
 * Cada monitor registrado ganha um "Canal": uma fila limitada e uma thread
 * própria que chama monitor.notificar(...). Assim:
 *  - a thread que atende o robô só ENFILEIRA o evento (offer não bloqueia);
 *  - um monitor lento atrasa apenas a própria fila, nunca o robô nem os
 *    outros monitores (requisito 5.2.3);
 *  - se notificar() lança exceção (monitor caiu), a fila enche ou uma
 *    chamada fica presa por mais de 3 s, o monitor é removido da lista.
 */
final class Notificador {

    private static final int CAPACIDADE_FILA = 4096;
    private static final long LIMITE_CHAMADA_MS = 3000;

    /** Lista de monitores: mapa concorrente, seguro entre as threads do RMI. */
    private final Map<MonitorRemoto, Canal> canais = new ConcurrentHashMap<MonitorRemoto, Canal>();

    /** Vigia que remove monitores cuja chamada está presa há muito tempo. */
    private final ScheduledExecutorService vigia = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "vigia-monitores");
        t.setDaemon(true);
        return t;
    });

    Notificador() {
        vigia.scheduleAtFixedRate(this::removerTravados, 1, 1, TimeUnit.SECONDS);
    }

    void registrar(MonitorRemoto monitor) {
        if (monitor == null) throw new IllegalArgumentException("monitor nulo");
        Canal novo = new Canal(monitor);
        if (canais.putIfAbsent(monitor, novo) == null) {
            novo.iniciar();
            System.out.println("[AMBIENTE] monitor registrado (" + canais.size() + " ativo(s))");
        }
    }

    void remover(MonitorRemoto monitor, String motivo) {
        Canal canal = canais.remove(monitor);
        if (canal != null) {
            canal.parar();
            System.out.println("[AMBIENTE] monitor removido: " + motivo + " (" + canais.size() + " ativo(s))");
        }
    }

    /** Chamado dentro de executar(): apenas enfileira, nunca espera o monitor. */
    void publicar(EventoRobo evento) {
        for (Canal canal : canais.values()) {
            if (!canal.fila.offer(evento)) {
                remover(canal.monitor, "fila cheia (monitor lento demais)");
            }
        }
    }

    private void removerTravados() {
        long agora = System.currentTimeMillis();
        for (Canal canal : canais.values()) {
            long inicio = canal.inicioChamada;
            if (inicio != 0 && agora - inicio > LIMITE_CHAMADA_MS) {
                remover(canal.monitor, "chamada travada há mais de " + LIMITE_CHAMADA_MS + " ms");
            }
        }
    }

    /** Fila + thread de entrega de um monitor. */
    private final class Canal implements Runnable {
        final MonitorRemoto monitor;
        final BlockingQueue<EventoRobo> fila = new ArrayBlockingQueue<EventoRobo>(CAPACIDADE_FILA);
        final Thread trabalhador;
        volatile boolean ativo = true;
        volatile long inicioChamada;   // 0 = nenhuma chamada em andamento

        Canal(MonitorRemoto monitor) {
            this.monitor = monitor;
            this.trabalhador = new Thread(this, "callback-monitor");
            this.trabalhador.setDaemon(true);
        }

        void iniciar() { trabalhador.start(); }

        void parar() {
            ativo = false;
            fila.clear();
            trabalhador.interrupt();
        }

        @Override
        public void run() {
            try {
                while (ativo) {
                    EventoRobo evento = fila.take();
                    inicioChamada = System.currentTimeMillis();
                    monitor.notificar(evento);          // chamada RMI ao monitor
                    inicioChamada = 0;
                }
            } catch (InterruptedException fim) {
                // canal parado
            } catch (Exception falha) {
                // Monitor inacessível (caiu, rede, etc.): sai da lista.
                remover(monitor, "inacessível (" + falha.getClass().getSimpleName() + ")");
            }
        }
    }
}
