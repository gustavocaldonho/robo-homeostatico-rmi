package comum;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * CONTRATO OBRIGATÓRIO do servidor de ambiente (não altere assinaturas).
 * O professor usará um servidor próprio, com outro mapa 6x6, que implementa
 * exatamente esta interface: o robô de cada grupo deve funcionar com ele.
 */
public interface AmbienteRemoto extends Remote {

    int DIMENSAO = 6;
    String NOME_PADRAO = "Ambiente";

    /** Nome do mapa carregado (ex.: "A", "B"). */
    String nome() throws RemoteException;

    /** Cria/reinicia a sessão do robô: pedras repostas, robô na posição inicial. */
    Pose iniciarEpisodio(String idRobo, int episodio) throws RemoteException;

    /** Lê os sensores F, D, E, A (obstáculo/borda) e P (pedra), relativos à orientação atual. */
    LeituraSensores lerSensores(String idRobo) throws RemoteException;

    /** Executa uma ação (custa 1 passo). */
    ResultadoAcao executar(String idRobo, Acao acao) throws RemoteException;

    /** O robô publica seu estado interno; o servidor repassa aos monitores. */
    void publicarEstado(String idRobo, EstadoInterno estado) throws RemoteException;

    /** Encerra o episódio e devolve as métricas reais (verdade-terreno). */
    RelatorioEpisodio encerrarEpisodio(String idRobo) throws RemoteException;

    /** Registro de monitores para callback. */
    void registrarMonitor(MonitorRemoto monitor) throws RemoteException;
    void removerMonitor(MonitorRemoto monitor) throws RemoteException;
}
