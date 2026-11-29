package comum;

import java.rmi.Remote;
import java.rmi.RemoteException;

/** Objeto remoto exportado pelo MONITOR; o ambiente o invoca a cada evento (callback). */
public interface MonitorRemoto extends Remote {
    void notificar(EventoRobo evento) throws RemoteException;
}
