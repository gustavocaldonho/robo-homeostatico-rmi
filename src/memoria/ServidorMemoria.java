package memoria;

import comum.MemoriaSomaticaRemota;
import comum.RegistroUtil;
import util.Parametros;

import java.nio.file.Paths;
import java.rmi.registry.Registry;

/**
 * Processo 4 de 4: servidor de memória somática (persistência do aprendizado).
 *
 * Exemplo:
 *   java -Djava.rmi.server.hostname=192.168.0.11 -cp bin memoria.ServidorMemoria
 *        --pasta dados/memoria --porta 1099
 */
public final class ServidorMemoria {

    public static void main(String[] args) throws Exception {
        Parametros p = new Parametros(args);
        util.Encerramento.configurar(p);
        String pasta = p.texto("pasta", "dados/memoria");
        String nome = p.texto("nome", MemoriaSomaticaRemota.NOME_PADRAO);
        int porta = p.inteiro("porta", 1099);
        int portaObjeto = p.inteiro("porta-objeto", 0);

        ServicoMemoria servico = new ServicoMemoria(Paths.get(pasta), portaObjeto);
        Registry registro = RegistroUtil.obterOuCriar(porta);
        registro.rebind(nome, servico);

        System.out.println("[MEMORIA] registrado como '" + nome + "' na porta " + porta
                + "; pasta " + Paths.get(pasta).toAbsolutePath() + "; chaves salvas: " + servico.listar());
    }
}
