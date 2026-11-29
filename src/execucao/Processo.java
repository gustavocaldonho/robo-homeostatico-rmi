package execucao;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Inicia uma classe do projeto numa JVM separada (outro processo do sistema
 * operacional), repassando a saída dela com um prefixo, ex.: "[AMBIENTE] ...".
 * Usado pela Demonstracao e pelos Experimentos para subir os 4 processos.
 */
final class Processo {

    private final String nome;
    private final java.lang.Process processo;
    private final CountDownLatch pronto = new CountDownLatch(1);
    private final Thread leitor;

    private Processo(String nome, java.lang.Process processo, final String marcaPronto, final PrintStream destino) {
        this.nome = nome;
        this.processo = processo;
        this.leitor = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(processo.getInputStream(), StandardCharsets.UTF_8))) {
                String linha;
                while ((linha = in.readLine()) != null) {
                    if (destino != null) destino.println(linha);
                    if (marcaPronto != null && linha.contains(marcaPronto)) pronto.countDown();
                }
            } catch (IOException fim) {
                // processo terminou
            }
            pronto.countDown();
        }, "saida-" + nome);
        leitor.setDaemon(true);
        leitor.start();
    }

    /**
     * @param marcaPronto texto que a JVM filha imprime quando está pronta (ou null)
     * @param destino     onde repassar a saída (null = descartar)
     */
    static Processo iniciar(String nome, String marcaPronto, PrintStream destino, String classe, String... args)
            throws IOException {
        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        List<String> cmd = new ArrayList<String>();
        cmd.add(java);
        cmd.add("-Dfile.encoding=UTF-8");
        cmd.add("-Dstdout.encoding=UTF-8");
        cmd.add("-Dsun.stdout.encoding=UTF-8");
        cmd.add("-Djava.rmi.server.hostname=127.0.0.1");
        cmd.add("-cp");
        cmd.add(System.getProperty("java.class.path"));
        cmd.add(classe);
        cmd.addAll(Arrays.asList(args));
        cmd.add("--encerrar-com-pai");   // a filha termina se esta JVM morrer (ver Encerramento)
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        return new Processo(nome, pb.start(), marcaPronto, destino);
    }

    /** Espera a marca de "pronto" aparecer na saída. */
    void aguardarPronto(int segundos) throws InterruptedException {
        if (!pronto.await(segundos, TimeUnit.SECONDS)) {
            throw new IllegalStateException(nome + " não ficou pronto em " + segundos + " s");
        }
        if (!processo.isAlive()) {
            throw new IllegalStateException(nome + " terminou inesperadamente (porta ocupada?)");
        }
    }

    /** Espera o processo terminar sozinho (ex.: o robô ao fim dos episódios). */
    int aguardarFim() throws InterruptedException {
        int codigo = processo.waitFor();
        leitor.join(2000);
        return codigo;
    }

    void encerrar() {
        if (processo.isAlive()) {
            processo.destroy();
            try {
                if (!processo.waitFor(3, TimeUnit.SECONDS)) processo.destroyForcibly();
            } catch (InterruptedException e) {
                processo.destroyForcibly();
            }
        }
    }
}
