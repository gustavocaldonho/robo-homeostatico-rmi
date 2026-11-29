package comum;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/** Utilitário: usa o RMI Registry da porta se já existir; senão, cria um neste processo. */
public final class RegistroUtil {
    private RegistroUtil() {}

    public static Registry obterOuCriar(int porta) throws RemoteException {
        try {
            Registry r = LocateRegistry.getRegistry(porta);
            r.list();                      // força contato: lança exceção se não houver registry
            System.out.println("[RMI] Usando registry existente na porta " + porta);
            return r;
        } catch (RemoteException naoExiste) {
            System.out.println("[RMI] Criando registry na porta " + porta);
            return LocateRegistry.createRegistry(porta);
        }
    }
}
