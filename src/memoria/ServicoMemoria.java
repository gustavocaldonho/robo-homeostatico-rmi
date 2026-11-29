package memoria;

import comum.MarcadoresSomaticos;
import comum.MemoriaSomaticaRemota;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Objeto remoto que guarda em disco os marcadores somáticos aprendidos.
 *
 * Cada chave vira um arquivo ".ser" na pasta configurada. O arquivo guarda
 * primeiro a chave (texto) e depois o objeto MarcadoresSomaticos serializado.
 * A gravação é feita num arquivo temporário e depois movida por cima do
 * definitivo, para que uma queda no meio da escrita não corrompa o que já
 * estava salvo. Os métodos são synchronized: dois robôs salvando ao mesmo
 * tempo não se atropelam.
 */
public final class ServicoMemoria extends UnicastRemoteObject implements MemoriaSomaticaRemota {

    private static final long serialVersionUID = 1L;
    private final transient Path pasta;

    public ServicoMemoria(Path pasta, int portaObjeto) throws IOException {
        super(portaObjeto);
        this.pasta = pasta;
        Files.createDirectories(pasta);
    }

    @Override
    public synchronized void salvar(String chave, MarcadoresSomaticos marcadores) throws RemoteException {
        if (marcadores == null) throw new RemoteException("marcadores nulos");
        Path destino = arquivoDa(chave);
        Path temporario = null;
        try {
            temporario = Files.createTempFile(pasta, "gravando-", ".tmp");
            try (OutputStream bruto = Files.newOutputStream(temporario);
                 ObjectOutputStream saida = new ObjectOutputStream(bruto)) {
                saida.writeUTF(chave);
                saida.writeObject(marcadores);
            }
            try {
                Files.move(temporario, destino, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException semAtomico) {
                Files.move(temporario, destino, StandardCopyOption.REPLACE_EXISTING);
            }
            System.out.println("[MEMORIA] salvo '" + chave + "': " + marcadores);
        } catch (IOException e) {
            throw new RemoteException("Falha ao salvar '" + chave + "'", e);
        } finally {
            if (temporario != null) {
                try { Files.deleteIfExists(temporario); } catch (IOException ignorada) { }
            }
        }
    }

    @Override
    public synchronized MarcadoresSomaticos carregar(String chave) throws RemoteException {
        Path arquivo = arquivoDa(chave);
        if (!Files.exists(arquivo)) {
            System.out.println("[MEMORIA] chave '" + chave + "' não existe");
            return null;   // contrato: null se não existir
        }
        try (InputStream bruto = Files.newInputStream(arquivo);
             ObjectInputStream entrada = new ObjectInputStream(bruto)) {
            entrada.readUTF();
            MarcadoresSomaticos m = (MarcadoresSomaticos) entrada.readObject();
            System.out.println("[MEMORIA] carregado '" + chave + "': " + m);
            return m;
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            throw new RemoteException("Falha ao carregar '" + chave + "'", e);
        }
    }

    @Override
    public synchronized List<String> listar() throws RemoteException {
        List<String> chaves = new ArrayList<String>();
        try (DirectoryStream<Path> arquivos = Files.newDirectoryStream(pasta, "*.ser")) {
            for (Path arquivo : arquivos) {
                try (InputStream bruto = Files.newInputStream(arquivo);
                     ObjectInputStream entrada = new ObjectInputStream(bruto)) {
                    chaves.add(entrada.readUTF());
                }
            }
        } catch (IOException e) {
            throw new RemoteException("Falha ao listar", e);
        }
        Collections.sort(chaves);
        return chaves;
    }

    /**
     * Nome de arquivo seguro: só letras, dígitos, '-' e '_' (impede que uma
     * chave como "../../x" escreva fora da pasta), mais um código do texto
     * original para chaves diferentes nunca caírem no mesmo arquivo.
     */
    private Path arquivoDa(String chave) throws RemoteException {
        if (chave == null || chave.trim().isEmpty() || chave.length() > 200) {
            throw new RemoteException("chave inválida");
        }
        String limpo = chave.replaceAll("[^A-Za-z0-9_-]", "_");
        return pasta.resolve(limpo + "_" + Integer.toHexString(chave.hashCode()) + ".ser");
    }
}
