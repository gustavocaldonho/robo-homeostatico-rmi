# Robô Homeostático Distribuído com Java RMI

Trabalho de Sistemas Distribuídos do Bacharelado em Sistemas de Informação.
Um robô móvel aprende a explorar um ambiente 6 × 6 e a recolher pedras a partir de
emoções simuladas, segundo a teoria da homeostase de António Damásio. A aplicação tem
quatro processos (quatro JVMs) que se comunicam somente por Java RMI.

**Grupo:** Gabriel Mallaguetti, Gustavo Caldonho, Jefferson Silva, Júlio César e Kaic Magalhães.

## Requisitos

- JDK 8 ou superior (testado com JDK 21, e compilado também com `--release 8`).
- Nenhuma biblioteca externa.

## Estrutura

| Pasta / pacote      | Conteúdo |
|---------------------|----------|
| `src/comum`         | Contrato RMI fornecido pelo professor, **inalterado** |
| `src/ambiente`      | `ServidorAmbiente`: mapa real, sessões por `idRobo`, regras de movimento, callback assíncrono |
| `src/memoria`       | `ServidorMemoria`: persistência dos marcadores somáticos em disco |
| `src/monitor`       | `Monitor`: cliente do ambiente e objeto remoto de callback |
| `src/robo`          | `Robo`, `Corpo`, `Emocao`, `MemoriaLocais`, `Cerebro` |
| `src/util`          | Leitura de parâmetros de linha de comando |
| `src/execucao`      | `Demonstracao` (sobe os 4 processos) e `Experimentos` (protocolo completo) |
| `src/testes`        | 34 verificações automáticas |
| `mapas`             | `ambienteA.txt` (treino), `ambienteB.txt` e `ambienteC.txt` (generalização) |
| `resultados`        | CSVs dos experimentos, tabelas de marcadores e logs dos monitores |
| `relatorio`         | Relatório em PDF e figuras |
| `video`             | Script e arquivos da animação comparativa dos dois robôs |

## Compilar

Na pasta do projeto:

```bash
javac -encoding UTF-8 -d bin $(find src -name '*.java')
```

No Windows (PowerShell):

```powershell
javac -encoding UTF-8 -d bin (Get-ChildItem -Recurse src -Filter *.java).FullName
```

No NetBeans: *File → Open Project*, escolher esta pasta e usar *Run* (F6). A classe principal
é `execucao.Demonstracao`, que sobe os quatro processos e mostra a execução no console.

## Executar os quatro processos

Ordem de inicialização: **1. Ambiente → 2. Memória → 3. Monitor → 4. Robô.**
Cada um num terminal (ou máquina) diferente. Os servidores criam o RMI Registry na porta
indicada se ainda não houver um; não é preciso rodar `rmiregistry`.

Em máquinas diferentes, cada JVM que **exporta** objetos remotos (ambiente, memória e monitor)
deve receber `-Djava.rmi.server.hostname=<IP da própria máquina>`. Se houver firewall, fixe a porta
do objeto com `--porta-objeto` e libere-a junto com a do Registry.

```bash
# 1. Servidor de ambiente (máquina 192.168.0.10)
java -Djava.rmi.server.hostname=192.168.0.10 -cp bin ambiente.ServidorAmbiente \
     --mapa mapas/ambienteA.txt --nome Ambiente --porta 1099

# 2. Servidor de memória somática (máquina 192.168.0.11)
java -Djava.rmi.server.hostname=192.168.0.11 -cp bin memoria.ServidorMemoria \
     --pasta dados/memoria --nome MemoriaSomatica --porta 1099

# 3. Monitor (máquina 192.168.0.12)
java -Djava.rmi.server.hostname=192.168.0.12 -cp bin monitor.Monitor \
     --host 192.168.0.10 --porta 1099 --nome Ambiente

# 4. Robô: treino de 30 episódios, salvando o aprendizado
java -cp bin robo.Robo --host 192.168.0.10 --porta 1099 --nome Ambiente --id grupo-robo \
     --episodios 30 --semente 1 --memoria-host 192.168.0.11 --memoria-porta 1099 \
     --salvar treinoA --csv resultados/meu_treino.csv
```

Robô em outro ambiente (por exemplo, o servidor do professor), carregando o que aprendeu:

```bash
java -cp bin robo.Robo --host <IP do professor> --porta 1099 --nome Ambiente --id grupo-robo \
     --episodios 1 --memoria-host 192.168.0.11 --carregar treinoA --csv resultados/laboratorio.csv
```

### Parâmetros

| Processo | Parâmetros (padrão) |
|----------|---------------------|
| `ambiente.ServidorAmbiente` | `--mapa` (mapas/ambienteA.txt), `--nome` (Ambiente), `--porta` (1099), `--porta-objeto` (0 = anônima), `--rotulo` (letra do arquivo) |
| `memoria.ServidorMemoria`   | `--pasta` (dados/memoria), `--nome` (MemoriaSomatica), `--porta` (1099), `--porta-objeto` (0) |
| `monitor.Monitor`           | `--host` (localhost), `--porta` (1099), `--nome` (Ambiente), `--porta-objeto` (0), `--detalhado` (false), `--log` (arquivo) |
| `robo.Robo`                 | `--host`, `--porta`, `--nome`, `--id` (robo-grupo), `--episodios` (30), `--semente` (1), `--pausa` (ms entre passos), `--carregar <chave>`, `--salvar <chave>`, `--memoria-host`, `--memoria-porta`, `--memoria-nome`, `--csv`, `--condicao` |

Cada robô deve usar um `--id` próprio: o contrato reinicia a sessão quando `iniciarEpisodio`
é chamado de novo com o mesmo identificador.

## Testes e experimentos

```bash
java -cp bin testes.Testes          # 34 verificações automáticas
java -cp bin execucao.Experimentos  # protocolo completo (cerca de 1 minuto)
```

`Experimentos` sobe os servidores em JVMs separadas e executa:

1. **Treino:** 10 sementes × 30 episódios no ambiente A, salvando os marcadores de cada
   semente no ServidorMemoria (`treinoA-s1` … `treinoA-s10`).
2. **Persistência:** derruba e reinicia o ServidorMemoria, que recarrega tudo do disco.
3. **Generalização:** nos ambientes B e C, para cada semente, um robô ingênuo e um robô que
   carrega os marcadores de A (10 episódios cada; o 1º episódio é a comparação do enunciado).

Os CSVs ficam em `resultados/treino` e `resultados/transferencia`. Passos, colisões,
células visitadas e pedras vêm de `encerrarEpisodio` (verdade do servidor); revisitas,
energia final, emoções e motivo de término vêm do próprio robô.

## Vídeo comparativo dos robôs

A execução normal do projeto (`execucao.Demonstracao` ou `execucao.Experimentos`) **não gera vídeo**.

**Jeito mais fácil (Windows):** dê dois cliques em `gerar_video.bat`, na raiz do projeto. Ele encontra o
Java e o Python, instala as bibliotecas na primeira vez, aproveita as classes já compiladas pelo NetBeans
(`build/classes`), gera o vídeo e o abre ao final. Se o projeto nunca foi compilado, rode-o uma vez no
NetBeans antes.

Para fazer os passos à mão:
instale Python 3 e as dependências do script e, na raiz do projeto, execute:

```powershell
python -m pip install pillow imageio-ffmpeg
python video/gerar_video.py
```

O script faz um treino de 5 episódios no ambiente A e executa, no ambiente B, um robô
sem aprendizado anterior e outro que carrega o treino. Ele captura os movimentos reais
pelo monitor RMI e gera os arquivos `video/saida/comparacao_robos.mp4` e
`video/saida/comparacao_robos.gif`. Os CSVs e o log dessa execução ficam na mesma pasta.
Cada nova execução do script atualiza esses arquivos. A animação dura cerca de 48 segundos.

Para refazer apenas a animação com as trajetórias já capturadas, sem executar os robôs de novo:

```powershell
python video/gerar_video.py --render-only
```

O script localiza a raiz do projeto automaticamente; se você estiver em outra pasta,
também pode chamá-lo pelo caminho completo.
