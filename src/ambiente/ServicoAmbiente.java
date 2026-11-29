package ambiente;

import comum.Acao;
import comum.AmbienteRemoto;
import comum.EstadoInterno;
import comum.EventoRobo;
import comum.LeituraSensores;
import comum.MonitorRemoto;
import comum.Pose;
import comum.RelatorioEpisodio;
import comum.ResultadoAcao;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Objeto remoto que implementa o contrato AmbienteRemoto.
 *
 * Concorrência: o RMI atende cada chamada em uma thread do seu pool, então
 *  - as sessões ficam num ConcurrentHashMap (idRobo -> Sessao);
 *  - cada operação sobre uma sessão roda dentro de synchronized(sessao),
 *    o que torna "conferir limite + aplicar ação + contar passo" atômico;
 *  - robôs diferentes usam sessões diferentes e não disputam o mesmo lock.
 */
public final class ServicoAmbiente extends UnicastRemoteObject implements AmbienteRemoto {

    private static final long serialVersionUID = 1L;

    private final transient Mapa mapa;
    private final String nomeMapa;
    private final transient ConcurrentMap<String, Sessao> sessoes = new ConcurrentHashMap<String, Sessao>();
    private final transient Notificador notificador = new Notificador();

    public ServicoAmbiente(Mapa mapa, String nomeMapa, int portaObjeto) throws RemoteException {
        super(portaObjeto);   // exporta o objeto (0 = porta anônima)
        this.mapa = mapa;
        this.nomeMapa = nomeMapa;
    }

    @Override
    public String nome() {
        return nomeMapa;
    }

    @Override
    public Pose iniciarEpisodio(String idRobo, int episodio) throws RemoteException {
        validarId(idRobo);
        Sessao nova = new Sessao(idRobo, episodio, mapa);
        Sessao antiga = sessoes.put(idRobo, nova);   // cria ou reinicia a sessão
        if (antiga != null) {
            synchronized (antiga) { antiga.relatorio(); }   // encerra a anterior, se havia
        }
        publicar(nova, EventoRobo.Tipo.INICIO_EPISODIO, "início em " + nova.pose(), null);
        return nova.pose();
    }

    @Override
    public LeituraSensores lerSensores(String idRobo) throws RemoteException {
        Sessao s = sessao(idRobo);
        synchronized (s) {
            return s.lerSensores();   // não consome passo
        }
    }

    @Override
    public ResultadoAcao executar(String idRobo, Acao acao) throws RemoteException {
        if (acao == null) throw new RemoteException("ação nula");
        Sessao s = sessao(idRobo);
        synchronized (s) {
            ResultadoAcao r = s.executar(acao);
            EventoRobo.Tipo tipo = r.colidiu ? EventoRobo.Tipo.COLISAO
                    : r.pedraRecolhida ? EventoRobo.Tipo.PEDRA
                    : EventoRobo.Tipo.MOVIMENTO;
            publicar(s, tipo, r.mensagem, null);
            return r;
        }
    }

    @Override
    public void publicarEstado(String idRobo, EstadoInterno estado) throws RemoteException {
        Sessao s = sessao(idRobo);
        synchronized (s) {
            publicar(s, EventoRobo.Tipo.ESTADO, "estado interno", estado);
        }
    }

    @Override
    public RelatorioEpisodio encerrarEpisodio(String idRobo) throws RemoteException {
        Sessao s = sessao(idRobo);
        synchronized (s) {
            RelatorioEpisodio r = s.relatorio();
            publicar(s, EventoRobo.Tipo.FIM_EPISODIO, r.toString(), null);
            return r;
        }
    }

    @Override
    public void registrarMonitor(MonitorRemoto monitor) throws RemoteException {
        if (monitor == null) throw new RemoteException("monitor nulo");
        notificador.registrar(monitor);
    }

    @Override
    public void removerMonitor(MonitorRemoto monitor) {
        notificador.remover(monitor, "pedido do próprio monitor");
    }

    // ------------------------------------------------------------------

    private void publicar(Sessao s, EventoRobo.Tipo tipo, String descricao, EstadoInterno estado) {
        notificador.publicar(new EventoRobo(s.idRobo, nomeMapa, s.episodio, s.passos(), tipo, descricao, estado));
    }

    private Sessao sessao(String idRobo) throws RemoteException {
        validarId(idRobo);
        Sessao s = sessoes.get(idRobo);
        if (s == null) throw new RemoteException("Robô '" + idRobo + "' sem episódio iniciado");
        return s;
    }

    private static void validarId(String idRobo) throws RemoteException {
        if (idRobo == null || idRobo.trim().isEmpty()) throw new RemoteException("idRobo vazio");
    }
}
