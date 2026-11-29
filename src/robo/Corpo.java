package robo;

import comum.Acao;
import comum.EstadoInterno;
import comum.ResultadoAcao;

/**
 * O "corpo" do robô: as variáveis homeostáticas (proto-self de Damásio).
 *
 *  Variável       Faixa   Ponto de ajuste   Eventos
 *  Energia E      0-100   100               -1 por ação; -1 extra na colisão; +15 ao recolher pedra
 *  Integridade I  0-100   100               -25 na colisão; +2 a cada passo sem colisão
 *  Tédio T        0-100   0                 -30 ao entrar em célula nova; +10 ao entrar em célula visitada
 *
 * Impulso (distância à homeostase):
 *   D = wE (100-E)/100 + wI (100-I)/100 + wT T/100,  com wE = 1,0; wI = 1,5; wT = 1,0
 * Bem-estar = -D.  Recompensa do passo r = D_antes - D_depois.
 * A recompensa vem só do corpo: não há pontuação externa do tipo "+10 por pedra".
 */
public final class Corpo {

    public static final double PESO_ENERGIA = 1.0;
    public static final double PESO_INTEGRIDADE = 1.5;
    public static final double PESO_TEDIO = 1.0;

    private double energia = 100;
    private double integridade = 100;
    private double tedio = 0;
    private double recompensa = 0;
    private Emocao emocao = Emocao.CALMA;

    public double energia() { return energia; }
    public double integridade() { return integridade; }
    public double tedio() { return tedio; }
    public double recompensa() { return recompensa; }
    public Emocao emocao() { return emocao; }

    /** Distância à homeostase. 0 = corpo perfeitamente regulado. */
    public double impulso() {
        return PESO_ENERGIA * (100 - energia) / 100
             + PESO_INTEGRIDADE * (100 - integridade) / 100
             + PESO_TEDIO * tedio / 100;
    }

    public double bemEstar() {
        return -impulso();
    }

    /**
     * "Sentir" a consequência da ação (self central: "bati e doeu").
     * Atualiza as variáveis, calcula a recompensa e avalia a emoção.
     *
     * @param celulaNova true se o robô entrou numa célula em que nunca esteve neste episódio
     */
    public void sentir(Acao acao, ResultadoAcao resultado, boolean celulaNova) {
        double antes = impulso();

        energia -= 1;
        if (resultado.colidiu) energia -= 1;
        if (resultado.pedraRecolhida) energia += 15;

        integridade += resultado.colidiu ? -25 : 2;

        if (resultado.moveu) tedio += celulaNova ? -30 : 10;

        energia = limitar(energia);
        integridade = limitar(integridade);
        tedio = limitar(tedio);

        recompensa = antes - impulso();
        emocao = avaliarEmocao(resultado.colidiu);
    }

    /** Emoções avaliadas após cada ação, em ordem de prioridade. */
    private Emocao avaliarEmocao(boolean colidiuAgora) {
        if (colidiuAgora || integridade < 60) return Emocao.MEDO;
        if (energia < 25) return Emocao.ANGUSTIA;
        if (recompensa > 0.15) return Emocao.ALEGRIA;
        if (tedio >= 50) return Emocao.TEDIO;
        return Emocao.CALMA;
    }

    /** Retrato do corpo enviado ao ambiente (que o repassa aos monitores). */
    public EstadoInterno retrato() {
        EstadoInterno e = new EstadoInterno();
        e.variaveis.put("E", energia);
        e.variaveis.put("I", integridade);
        e.variaveis.put("T", tedio);
        e.emocao = emocao.name();
        e.bemEstar = bemEstar();
        e.recompensa = recompensa;
        return e;
    }

    /** Cria um corpo num estado dado (usado nos testes do exemplo numérico do enunciado). */
    public static Corpo comEstado(double energia, double integridade, double tedio) {
        Corpo c = new Corpo();
        c.energia = energia;
        c.integridade = integridade;
        c.tedio = tedio;
        return c;
    }

    private static double limitar(double v) {
        return Math.max(0, Math.min(100, v));
    }
}
