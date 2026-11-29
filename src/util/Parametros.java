package util;

import java.util.HashMap;
import java.util.Map;

/**
 * Lê parâmetros de linha de comando no formato "--opcao valor".
 * Todos os processos usam esta classe, de modo que host, porta, nome do
 * objeto remoto e idRobo podem ser trocados sem recompilar (requisito 5.2.5).
 */
public final class Parametros {

    private final Map<String, String> valores = new HashMap<String, String>();

    public Parametros(String[] argumentos) {
        for (int i = 0; i < argumentos.length; i++) {
            String atual = argumentos[i];
            if (!atual.startsWith("--")) {
                throw new IllegalArgumentException("Opção inválida: " + atual + " (use --opcao valor)");
            }
            String chave = atual.substring(2);
            // Uma opção sem valor (ex.: --ajuda) é tratada como "true".
            if (i + 1 < argumentos.length && !argumentos[i + 1].startsWith("--")) {
                valores.put(chave, argumentos[++i]);
            } else {
                valores.put(chave, "true");
            }
        }
    }

    public boolean tem(String chave) {
        return valores.containsKey(chave);
    }

    public String texto(String chave, String padrao) {
        String valor = valores.get(chave);
        return valor != null ? valor : padrao;
    }

    public int inteiro(String chave, int padrao) {
        return Integer.parseInt(texto(chave, String.valueOf(padrao)));
    }

    public long longo(String chave, long padrao) {
        return Long.parseLong(texto(chave, String.valueOf(padrao)));
    }

    public boolean logico(String chave, boolean padrao) {
        return Boolean.parseBoolean(texto(chave, String.valueOf(padrao)));
    }
}
