package comum;

/**
 * Direções absolutas na matriz. Linha 0 fica ao NORTE (topo).
 * A ordem (N, L, S, O) segue o sentido horário: girar à direita = +1.
 */
public enum Direcao {
    NORTE(-1, 0), LESTE(0, 1), SUL(1, 0), OESTE(0, -1);

    public final int dLinha;
    public final int dColuna;

    Direcao(int dLinha, int dColuna) {
        this.dLinha = dLinha;
        this.dColuna = dColuna;
    }

    public Direcao direita()  { return values()[(ordinal() + 1) % 4]; }
    public Direcao oposta()   { return values()[(ordinal() + 2) % 4]; }
    public Direcao esquerda() { return values()[(ordinal() + 3) % 4]; }

    /** Converte uma ação relativa (FRENTE, DIREITA...) em direção absoluta. */
    public Direcao aplicar(Acao relativa) {
        switch (relativa) {
            case FRENTE:   return this;
            case DIREITA:  return direita();
            case ESQUERDA: return esquerda();
            case TRAS:     return oposta();
            default: throw new IllegalArgumentException("Ação não é de movimento: " + relativa);
        }
    }

    /** Operação inversa: qual ação relativa leva desta orientação à direção 'alvo'. */
    public Acao relativaPara(Direcao alvo) {
        int giro = (alvo.ordinal() - ordinal() + 4) % 4;
        switch (giro) {
            case 0:  return Acao.FRENTE;
            case 1:  return Acao.DIREITA;
            case 2:  return Acao.TRAS;
            default: return Acao.ESQUERDA;
        }
    }
}
