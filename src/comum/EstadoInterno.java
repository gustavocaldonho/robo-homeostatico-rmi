package comum;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Retrato do "corpo" do robô em um instante (o proto-self de Damásio):
 * variáveis homeostáticas, emoção vigente, bem-estar e recompensa do último passo.
 * O conteúdo do mapa de variáveis é livre: cada grupo publica as suas.
 */
public class EstadoInterno implements Serializable {
    private static final long serialVersionUID = 1L;

    public final LinkedHashMap<String, Double> variaveis = new LinkedHashMap<String, Double>();
    public String emocao;
    public double bemEstar;     // por convenção: -impulso (0 = homeostase perfeita)
    public double recompensa;   // redução do impulso no último passo

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : variaveis.entrySet()) {
            sb.append(e.getKey()).append('=').append(String.format("%.0f", e.getValue())).append(' ');
        }
        sb.append(String.format("emoção=%s bem-estar=%.3f r=%+.3f", emocao, bemEstar, recompensa));
        return sb.toString();
    }
}
