package comum;

import java.io.Serializable;

/** Evento repassado pelo ambiente aos monitores registrados (callback RMI). */
public class EventoRobo implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Tipo { INICIO_EPISODIO, MOVIMENTO, COLISAO, PEDRA, ESTADO, FIM_EPISODIO }

    public final String idRobo;
    public final String ambiente;
    public final int episodio;
    public final int passo;
    public final Tipo tipo;
    public final String descricao;
    public final EstadoInterno estado;   // pode ser null

    public EventoRobo(String idRobo, String ambiente, int episodio, int passo,
                      Tipo tipo, String descricao, EstadoInterno estado) {
        this.idRobo = idRobo;
        this.ambiente = ambiente;
        this.episodio = episodio;
        this.passo = passo;
        this.tipo = tipo;
        this.descricao = descricao;
        this.estado = estado;
    }

    @Override
    public String toString() {
        return String.format("[%s|%s|ep%02d|p%03d] %-15s %s", idRobo, ambiente, episodio, passo,
                tipo, descricao + (estado != null ? " | " + estado : ""));
    }
}
