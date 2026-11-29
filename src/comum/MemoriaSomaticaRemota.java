package comum;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * CONTRATO OBRIGATÓRIO do repositório remoto de marcadores somáticos.
 * Permite que o aprendizado sobreviva ao processo do robô e seja levado
 * para outro ambiente (teste de generalização).
 */
public interface MemoriaSomaticaRemota extends Remote {

    String NOME_PADRAO = "MemoriaSomatica";

    void salvar(String chave, MarcadoresSomaticos marcadores) throws RemoteException;

    /** Devolve null se a chave não existir. */
    MarcadoresSomaticos carregar(String chave) throws RemoteException;

    List<String> listar() throws RemoteException;
}
