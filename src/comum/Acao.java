package comum;

/**
 * Ações que o robô pode solicitar ao ambiente.
 *
 * FRENTE, DIREITA, ESQUERDA e TRAS são RELATIVAS à orientação atual:
 * o robô gira para a direção indicada e tenta avançar uma célula.
 * Se houver obstáculo ou borda, ele permanece na célula (já com a nova
 * orientação) e ocorre uma colisão.
 *
 * RECOLHER recolhe a pedra da célula atual (se houver).
 */
public enum Acao {
    FRENTE, DIREITA, ESQUERDA, TRAS, RECOLHER;

    /** As quatro ações de locomoção, na ordem usada pelos vetores de marcadores. */
    public static final Acao[] MOVIMENTOS = { FRENTE, DIREITA, ESQUERDA, TRAS };

    public boolean ehMovimento() {
        return this != RECOLHER;
    }
}
