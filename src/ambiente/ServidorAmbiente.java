package ambiente;

import comum.AmbienteRemoto;
import comum.RegistroUtil;
import util.Parametros;

import java.nio.file.Paths;
import java.rmi.registry.Registry;

/**
 * Processo 1 de 4: servidor de ambiente.
 *
 * Exemplo:
 *   java -Djava.rmi.server.hostname=192.168.0.10 -cp bin ambiente.ServidorAmbiente
 *        --mapa mapas/ambienteA.txt --nome Ambiente --porta 1099
 */
public final class ServidorAmbiente {

    public static void main(String[] args) throws Exception {
        Parametros p = new Parametros(args);
        util.Encerramento.configurar(p);
        String arquivo = p.texto("mapa", "mapas/ambienteA.txt");
        String nomeRegistro = p.texto("nome", AmbienteRemoto.NOME_PADRAO);
        String nomeMapa = p.texto("rotulo", rotuloDoArquivo(arquivo));
        int porta = p.inteiro("porta", 1099);
        int portaObjeto = p.inteiro("porta-objeto", 0);   // 0 = porta anônima; fixe se houver firewall

        Mapa mapa = new Mapa(Paths.get(arquivo));
        ServicoAmbiente servico = new ServicoAmbiente(mapa, nomeMapa, portaObjeto);

        Registry registro = RegistroUtil.obterOuCriar(porta);
        registro.rebind(nomeRegistro, servico);

        System.out.println("[AMBIENTE] mapa " + nomeMapa + ": " + mapa.celulasLivres() + " células livres, "
                + mapa.totalPedras() + " pedras, início " + mapa.inicio());
        System.out.println("[AMBIENTE] registrado como '" + nomeRegistro + "' na porta " + porta + ". Aguardando robôs...");
        // O objeto exportado mantém a JVM viva: não é preciso laço no main.
    }

    /** "mapas/ambienteA.txt" -> "A". */
    static String rotuloDoArquivo(String caminho) {
        String nome = Paths.get(caminho).getFileName().toString().replace(".txt", "");
        return nome.startsWith("ambiente") && nome.length() > 8 ? nome.substring(8) : nome;
    }
}
