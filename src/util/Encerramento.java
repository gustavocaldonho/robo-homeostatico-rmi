package util;

/**
 * Quando um processo é iniciado pela Demonstracao ou pelos Experimentos
 * (opção --encerrar-com-pai), ele termina sozinho se o processo pai morrer.
 * Sem isso, ao parar a execução no NetBeans, os servidores filhos ficariam
 * rodando e ocupando a porta do Registry.
 *
 * Funciona porque a entrada padrão da JVM filha é um "cano" ligado ao pai:
 * quando o pai termina, a leitura chega ao fim (EOF).
 */
public final class Encerramento {

    private Encerramento() { }

    public static void configurar(Parametros p) {
        if (!p.tem("encerrar-com-pai")) return;
        Thread vigia = new Thread(() -> {
            try {
                while (System.in.read() != -1) {
                    // ignora qualquer entrada
                }
            } catch (Exception ignorada) {
                // fim do cano
            }
            System.exit(0);
        }, "vigia-processo-pai");
        vigia.setDaemon(true);
        vigia.start();
    }
}
