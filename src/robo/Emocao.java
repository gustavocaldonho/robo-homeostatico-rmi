package robo;

/**
 * As cinco emoções do robô e o efeito de cada uma no comportamento.
 *
 * Para Damásio, emoção é um programa de ação disparado pelo estado do corpo.
 * Aqui cada emoção muda DE FATO a forma de decidir:
 *  - temperatura (tau) da escolha softmax sobre os marcadores somáticos:
 *    tau baixo = segue os marcadores com rigor; tau alto = arrisca mais;
 *  - usaMemoria: se a emoção aciona a deliberação pelo self autobiográfico
 *    (caminhar, por busca em largura, até a célula livre não visitada mais
 *    próxima quando não há vizinho novo).
 *
 * Nenhuma emoção tem o mesmo par (tau, usaMemoria) que outra, de modo que
 * não há rótulo sem efeito.
 */
public enum Emocao {

    /** Colidiu agora ou integridade abaixo de 60: cautela máxima. */
    MEDO(0.05, false, "cautela: segue os marcadores com rigor"),

    /** Energia abaixo de 25: cautela e busca deliberada de células novas, onde pode haver alimento (pedra). */
    ANGUSTIA(0.05, true, "cautela + busca de alimento em células não visitadas"),

    /** Bem-estar melhorou bastante (r > 0,15): o robô fica mais aberto e repete o que deu certo sem rigidez. */
    ALEGRIA(0.15, false, "abertura moderada"),

    /** Tédio interno alto (T >= 50): mais variação e busca deliberada na memória. */
    TEDIO(0.30, true, "variação alta + busca deliberada na memória"),

    /** Nenhuma das anteriores. */
    CALMA(0.10, false, "comportamento padrão");

    public final double temperatura;
    public final boolean usaMemoria;
    public final String efeito;

    Emocao(double temperatura, boolean usaMemoria, String efeito) {
        this.temperatura = temperatura;
        this.usaMemoria = usaMemoria;
        this.efeito = efeito;
    }
}
