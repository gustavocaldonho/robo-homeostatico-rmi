---
lang: pt-BR
documentclass: article
papersize: a4
geometry: margin=2.4cm
fontsize: 11pt
colorlinks: true
linkcolor: azul
urlcolor: azul
toccolor: black
numbersections: true
header-includes: |
  \input{cabecalho.tex}
---

```{=latex}
\begin{titlepage}
\thispagestyle{empty}
\centering
{\large Bacharelado em Sistemas de Informação\par}
{\large Sistemas Distribuídos\par}
\vspace{4.2cm}
{\Huge\bfseries\color{azul} Robô Homeostático Distribuído\\[0.3em] com Java RMI\par}
\vspace{0.8cm}
{\Large Aprendizado de um robô móvel guiado pela teoria\\ da homeostase de António Damásio\par}
\vspace{3.2cm}
{\large\bfseries Integrantes\par}
\vspace{0.4cm}
\begin{tabular}{l l}
\toprule
\textbf{Nome} & \textbf{RA} \\
\midrule
Gabriel Mallaguetti & %%RA_GABRIEL%% \\
Gustavo Caldonho & %%RA_GUSTAVO%% \\
Jefferson Silva & %%RA_JEFFERSON%% \\
Júlio César & %%RA_JULIO%% \\
Kaic Magalhães & %%RA_KAIC%% \\
\bottomrule
\end{tabular}
\vfill
{\large Novembro de 2026\par}
\end{titlepage}
\tableofcontents
\newpage
```

# Introdução

Este trabalho implementa, em Java, uma aplicação distribuída que simula o aprendizado de um
robô móvel num ambiente 6 × 6 com obstáculos e pedras. O robô não conhece o mapa: percebe apenas
cinco sensores booleanos relativos à sua orientação e precisa percorrer todo o ambiente e recolher
as pedras. Ele não vem programado com a regra "não avance contra obstáculos". O comportamento
emerge de um corpo simulado com variáveis homeostáticas, de emoções disparadas pelo estado desse
corpo e de marcadores somáticos aprendidos a partir da variação do bem-estar, conforme a teoria de
António Damásio.

A aplicação tem quatro processos, quatro JVMs capazes de rodar em máquinas diferentes:
o **ServidorAmbiente**, o **Robô**, o **Monitor** e o **ServidorMemoria**. Eles se comunicam
exclusivamente por Java RMI, incluindo um *callback* do ambiente para o monitor. O contrato
fornecido pelo professor (pacote `comum`) foi usado sem nenhuma alteração. Os treze arquivos
entregues são idênticos byte a byte aos originais, o que foi verificado por hash SHA-256.

Os resultados mostram aprendizado mensurável e transferível. No ambiente de treino, a média de
colisões cai de 54,0 no primeiro episódio para 2,2 nos episódios 26 a 30, e a de passos cai de 205
para 66 (10 sementes × 30 episódios). Em dois ambientes novos, o robô que carrega do ServidorMemoria
os marcadores aprendidos em A colide, no primeiro episódio, 25 vezes menos que um robô ingênuo no
ambiente B e 18 vezes menos no ambiente C.

# Fundamentação teórica

## Homeostase: a vida como regulação

Para Damásio, a homeostase não é apenas a manutenção de um equilíbrio estático, mas o conjunto
de processos pelos quais o organismo mantém suas variáveis internas (energia disponível,
temperatura, integridade dos tecidos, composição química) dentro de uma faixa compatível com a
continuidade da vida e, além disso, favorável ao seu florescimento (DAMÁSIO, 2018). Cada variável
tem um ponto de ajuste. O afastamento desse ponto cria uma necessidade, um impulso, que motiva o
organismo a agir para corrigi-lo. Em *A estranha ordem das coisas*, Damásio trata a homeostase como
o imperativo que antecede a mente e a cultura: muito antes de haver sentimentos, organismos
simples já regulam a própria vida.

Em *Em busca de Espinosa* (DAMÁSIO, 2004), a regulação homeostática é descrita como uma
hierarquia, frequentemente apresentada como uma árvore. Nos ramos inferiores estão o metabolismo
e os reflexos básicos. Acima vêm as respostas de dor e prazer e, em seguida, os impulsos e
motivações (fome, sede, curiosidade). No alto ficam as emoções propriamente ditas. Cada nível
incorpora partes dos níveis inferiores. A ideia se ajusta bem a um robô: o reflexo de recolher a
pedra pertence aos ramos baixos, o impulso de explorar pertence ao meio e as emoções que modulam a
decisão ocupam o topo.

## Emoções e sentimentos

Damásio distingue com cuidado emoção de sentimento. **Emoções** são programas de ação, em grande
parte automáticos, executados no corpo quando o organismo detecta uma mudança relevante, interna
ou externa: medo diante de um dano, alegria diante de uma melhora (DAMÁSIO, 1996; 2004).
**Sentimentos** são a percepção, pelo próprio organismo, desses estados do corpo: o mapa mental
de como o corpo está. Em *O erro de Descartes*, Damásio separa ainda as emoções primárias, inatas
e disparadas por características do estímulo, das secundárias, aprendidas pela associação entre
categorias de situações e estados corporais.

Para o robô, essa distinção se traduz assim: a **emoção** é o programa que muda o modo de
decidir; o **sentimento** é a leitura que o robô faz das próprias variáveis e a classificação do
momento como medo, tédio, alegria etc. Uma emoção só cumpre o papel previsto na teoria se tiver
efeito sobre o comportamento. Por isso, no modelo deste trabalho, cada emoção altera de maneira
distinta a forma de escolher a ação.

## Três níveis de self

Em *O mistério da consciência* (DAMÁSIO, 2000) e em *E o cérebro criou o homem* (DAMÁSIO, 2011),
Damásio propõe que o self se constrói em três níveis:

- **Proto-self:** o mapeamento contínuo e não consciente do estado do corpo.
- **Self central:** surge quando o organismo relaciona uma mudança do proto-self a um objeto ou
  acontecimento ("bati e doeu"). É um self do aqui e agora.
- **Self autobiográfico:** usa a memória de experiências passadas para situar o organismo no
  tempo e planejar.

## A hipótese do marcador somático

A hipótese do marcador somático (DAMÁSIO, 1996) propõe que as experiências deixam marcas que
associam situações e escolhas a estados corporais bons ou ruins. Diante de uma situação parecida,
essas marcas enviesam a decisão antes de qualquer cálculo detalhado: uma opção que no passado
levou a um estado ruim "parece ruim" de antemão e tende a ser descartada. Damásio formulou a
hipótese a partir de pacientes com lesão pré-frontal ventromedial, que mantinham o raciocínio
lógico intacto mas tomavam decisões desastrosas na vida pessoal. Experimentos com a *Iowa
Gambling Task* mostraram que pessoas sem lesão passam a evitar as opções arriscadas antes de
conseguirem explicar por quê (BECHARA *et al.*, 1997). É essa hipótese que transforma emoção em
aprendizado no nosso robô.

## Da teoria à computação

Man e Damásio (2019) defendem que máquinas com algo semelhante a sentimentos exigiriam um "corpo"
cuja integridade estivesse em risco, com variáveis a regular, e não apenas uma função de
recompensa externa. Keramati e Gutkin (2014) formalizam essa intuição no *aprendizado por reforço
homeostático*: a recompensa de uma ação é definida como a redução da distância entre o estado
interno e o ponto de ajuste. Mostram que maximizar essa recompensa equivale a manter a homeostase.
Cañamero (1997) já havia usado motivações e emoções derivadas de variáveis fisiológicas
simuladas para selecionar ações em agentes autônomos.

O modelo deste trabalho segue essa linha. A recompensa vem do corpo (variação do impulso), as
emoções modulam a exploração e os marcadores somáticos são aprendidos por diferença temporal.
Os nomes das emoções são abstrações funcionais: o modelo não pretende reproduzir a experiência
subjetiva, e sim a função que Damásio atribui a cada elemento.

# Arquitetura distribuída

## Processos e objetos remotos

```{=latex}
\begin{figure}[H]
\centering
\includegraphics[width=0.93\textwidth]{../figuras/arquitetura.png}
\caption{Os quatro processos, os objetos remotos e as chamadas. Setas tracejadas são operações
no RMI Registry; a seta laranja é o callback do ambiente para o monitor.}
\end{figure}
```

| Processo | Classe principal | Papel |
|---|---|---|
| ServidorAmbiente | `ambiente.ServidorAmbiente` | Exporta `ServicoAmbiente` (implementa `AmbienteRemoto`). Guarda o mapa real, simula sensores e ações, mantém uma sessão por `idRobo` e notifica os monitores. |
| Robô | `robo.Robo` | Cliente RMI. Contém o corpo, as emoções, a memória de locais e o cérebro. |
| Monitor | `monitor.Monitor` | Cliente do ambiente (faz `lookup` e `registrarMonitor`) e servidor do objeto `MonitorRemoto`, chamado pelo ambiente a cada evento. |
| ServidorMemoria | `memoria.ServidorMemoria` | Exporta `ServicoMemoria` (implementa `MemoriaSomaticaRemota`) e grava os marcadores em disco. |

Os servidores registram seus objetos com `rebind`, usando o utilitário `RegistroUtil` do pacote
`comum`, que reaproveita um Registry existente na porta ou cria um. Os nomes padrão são as
constantes do contrato, `AmbienteRemoto.NOME_PADRAO` ("Ambiente") e
`MemoriaSomaticaRemota.NOME_PADRAO` ("MemoriaSomatica"). Host, porta, nome registrado, `idRobo`,
chave de memória e quantidade de episódios são parâmetros de linha de comando
(`--host`, `--porta`, `--nome`, `--id` etc.). Assim, o robô se conecta ao servidor do professor
sem recompilar. Em máquinas diferentes, cada JVM que exporta objetos recebe
`-Djava.rmi.server.hostname=<IP>`. Também é possível fixar a porta de exportação com
`--porta-objeto`, para atravessar o firewall do laboratório.

## O contrato

O pacote `comum` foi copiado do kit do professor sem nenhuma alteração. Todo o código do grupo
usa as classes de dados exatamente como foram definidas: o enum `EventoRobo.Tipo`, o
`EstadoInterno` com seu `LinkedHashMap` de variáveis, o `RelatorioEpisodio` com `pedrasTotal` e o
`MarcadoresSomaticos` com a representação textual e o vetor de quatro valores por situação, na
ordem de `Acao.MOVIMENTOS`. As métricas que o contrato não traz (revisitas, energia final e motivo
de término) são calculadas pelo próprio robô, a partir do que ele sabe sobre si.

## Ciclo de um passo

1. O robô chama `lerSensores` (não consome passo) e atualiza a memória de locais.
2. O cérebro decide em três camadas: reflexo, deliberação ou marcadores (Seção 4.4).
3. O robô chama `executar(idRobo, ação)`. O ambiente aplica as regras, conta o passo,
   **enfileira** um evento `MOVIMENTO`, `COLISAO` ou `PEDRA` para os monitores e devolve
   `ResultadoAcao`.
4. O robô atualiza a odometria, "sente" a consequência no corpo, lê os novos sensores e atualiza
   o marcador somático.
5. O robô chama `publicarEstado` com o retrato do corpo. O ambiente enfileira um evento `ESTADO`.
6. Em paralelo, a thread de entrega de cada monitor chama `notificar` (callback), sem nunca
   segurar a thread que atende o robô.

## Sessões independentes e concorrência

O RMI atende cada chamada numa thread do seu pool, então o estado compartilhado precisa de
proteção. As sessões ficam num `ConcurrentHashMap<String, Sessao>`. Cada operação sobre uma sessão
é feita dentro de `synchronized(sessao)`, o que torna atômica a sequência "conferir o limite de 400
passos, aplicar a ação, contar o passo e notificar". Robôs com `idRobo` diferentes usam sessões e
travas diferentes. Cada sessão tem sua própria cópia das pedras e dos contadores, e por isso não
interferem entre si. O mapa é imutável depois de carregado e pode ser lido por todas as threads
sem trava.

```java
public ResultadoAcao executar(String idRobo, Acao acao) throws RemoteException {
    Sessao s = sessao(idRobo);
    synchronized (s) {
        ResultadoAcao r = s.executar(acao);
        EventoRobo.Tipo tipo = r.colidiu ? EventoRobo.Tipo.COLISAO
                : r.pedraRecolhida ? EventoRobo.Tipo.PEDRA : EventoRobo.Tipo.MOVIMENTO;
        publicar(s, tipo, r.mensagem, null);   // apenas enfileira: não espera o monitor
        return r;
    }
}
```

O teste automático de concorrência dispara 800 ações com 8 threads simultâneas no mesmo robô. O
servidor aceita exatamente 400 e recusa as demais. Quando dois clientes usam o mesmo `idRobo`, o
contrato determina que `iniciarEpisodio` reinicie a sessão. O servidor então encerra a sessão
anterior e passa a responder à nova. Por isso, cada robô recebe um identificador próprio na linha
de comando.

## Callback não bloqueante e tratamento de falhas

O `Notificador` dá a cada monitor registrado um canal com uma fila limitada
(`ArrayBlockingQueue` de 4.096 eventos) e uma thread própria de entrega. A thread do RMI que
atende o robô só faz `offer` na fila, que nunca espera:

```java
void publicar(EventoRobo evento) {
    for (Canal canal : canais.values()) {
        if (!canal.fila.offer(evento)) {
            remover(canal.monitor, "fila cheia (monitor lento demais)");
        }
    }
}
```

Um monitor é removido da lista em três casos:

- `notificar` lança exceção (monitor caiu ou ficou inacessível);
- a fila enche (monitor lento demais);
- uma chamada fica presa por mais de 3 segundos. Um vigia verifica isso a cada segundo.

No teste automático, com um monitor que demora 10 s por chamada, outro que lança exceção e um
normal, 52 chamadas do robô terminaram em menos de 100 ms. O monitor normal recebeu os 52 eventos,
o que falhava foi removido no primeiro erro e o travado foi removido pelo vigia. Nos experimentos,
o monitor do ambiente A recebeu 21.957 eventos de estado, exatamente o total de passos dos 300
episódios de treino.

Outras falhas tratadas:

- O ServidorMemoria grava num arquivo temporário e depois o move por cima do definitivo, de modo
  que uma queda no meio da escrita não corrompe o aprendizado salvo.
- Os nomes de arquivo são sanitizados, para que uma chave como `../x` não escreva fora da pasta.
- No robô, uma falha remota interrompe a execução e preserva as linhas de CSV já gravadas.
  O robô não repete `executar` automaticamente, porque a resposta pode ter se perdido depois de a
  ação já ter sido aplicada, e repetir duplicaria o passo.

# Modelo do robô

## Variáveis homeostáticas, impulso e bem-estar

| Variável | Faixa | Ponto de ajuste | Eventos que a alteram |
|---|---|---|---|
| Energia E | 0–100 | 100 | −1 por ação; −1 extra na colisão; +15 ao recolher pedra |
| Integridade I | 0–100 | 100 | −25 na colisão; +2 a cada passo sem colisão |
| Tédio T | 0–100 | 0 | −30 ao entrar em célula nova; +10 ao entrar em célula já visitada |

A pedra funciona como alimento. O impulso, distância à homeostase, usa os pesos
$w_E = 1{,}0$, $w_I = 1{,}5$ e $w_T = 1{,}0$:

$$D = w_E\frac{100-E}{100} + w_I\frac{100-I}{100} + w_T\frac{T}{100}, \qquad \text{bem-estar} = -D, \qquad r = D_{antes} - D_{depois}.$$

A recompensa vem só do corpo: não existe pontuação externa do tipo "+10 por pedra". Os testes
automáticos conferem o exemplo numérico do enunciado. Partindo de $E=80$, $I=100$, $T=40$
($D = 0{,}60$), entrar em célula nova dá $r=+0{,}29$ (alegria), entrar em célula visitada dá
$r=-0{,}11$ (tédio) e colidir dá $r=-0{,}395$ (medo). O exercício 2 também é conferido: com
$E=70$, $I=90$, $T=20$, recolher a pedra dá $r=+0{,}17$.

## Emoções e seus efeitos

As emoções são avaliadas após cada ação, em ordem de prioridade. Cada uma tem um par
(temperatura da softmax, uso da memória) diferente, de modo que nenhuma é um rótulo sem efeito:

| Emoção | Disparo | τ | Deliberação pela memória | Efeito |
|---|---|---|---|---|
| Medo | colidiu agora ou I < 60 | 0,05 | não | cautela: segue os marcadores com rigor |
| Angústia | E < 25 | 0,05 | sim | cautela e busca de alimento em células novas |
| Alegria | r > 0,15 | 0,15 | não | abertura moderada |
| Tédio | T ≥ 50 | 0,30 | sim | mais variação e busca deliberada na memória |
| Calma | nenhuma das anteriores | 0,10 | não | comportamento padrão |

O grupo fez duas alterações em relação ao modelo de referência, ambas para que as cinco emoções
tenham efeitos distintos. Na referência, alegria e calma tinham o mesmo τ = 0,10, e medo e
angústia o mesmo τ = 0,05, o que as tornaria indistinguíveis no comportamento.

- **Alegria com τ = 0,15.** Damásio associa os estados positivos a uma maior abertura do
  organismo ao ambiente. O robô alegre continua seguindo os marcadores, mas com mais margem para
  variar do que o robô calmo.
- **Angústia com busca de alimento.** A angústia é disparada pela falta de energia, e só as
  pedras repõem energia. Como o robô só detecta uma pedra quando está sobre ela, o comportamento
  com mais chance de encontrar alimento é ir à célula livre não visitada mais próxima. Por isso a
  angústia aciona a mesma deliberação pela memória que o tédio, mas com cautela máxima (τ = 0,05).

A tabela da Seção 7.4 do enunciado mostra o efeito da temperatura. Com os marcadores
$M = (0{,}003;\ 0{,}435;\ 0{,}007;\ 0{,}039)$, o robô calmo escolhe DIREITA com probabilidade 0,956,
e o entediado com 0,573. Os dois valores são conferidos por teste automático. Com τ = 0,05 (medo),
a probabilidade sobe para 0,9993: o robô assustado praticamente só repete o que já se mostrou seguro.

## Codificação da situação

A chave da tabela de marcadores é **egocêntrica**. Para cada direção relativa (Frente, Direita,
Esquerda, Atrás), registra-se um símbolo:

- `B`: o sensor indica obstáculo ou borda;
- `N`: livre e ainda não visitada;
- `V`: livre e já visitada.

Exemplo: `F=B D=N E=V A=V`. São no máximo $3^4 = 81$ situações. A representação foi gravada como
`"EGO"` no campo `representacao` de `MarcadoresSomaticos`.

Essa escolha é central para a indagação 1. A chave **não contém coordenadas nem orientação
absoluta**, apenas relações locais que o robô percebe em qualquer mapa. Ela combina o que os
sensores dizem agora (proto-self e percepção) com o que a memória de locais sabe sobre as vizinhas
(self autobiográfico). Uma chave com coordenadas (linha, coluna) aprenderia mais sobre o ambiente A
e nada transferiria para outro mapa. Uma chave só com os sensores não distinguiria uma vizinha
nova de uma já visitada, e o tédio não teria como ser aprendido.

O símbolo `B` não proíbe nenhuma ação. Com a tabela zerada, as quatro direções têm probabilidade
0,25 cada, inclusive a que avança contra a parede, e o teste automático confere isso. A aversão a
obstáculos é aprendida com a dor da colisão.

## Decisão em três camadas e aprendizado

1. **Reflexo (inato):** se o sensor P está ativo, RECOLHER.
2. **Deliberação (self autobiográfico):** se a emoção é tédio ou angústia e não há vizinho livre
   novo, o robô faz uma busca em largura, só por células que sabe estarem livres, até a célula
   livre não visitada mais próxima, e dá o primeiro passo desse caminho.
3. **Marcadores somáticos:** caso contrário, sorteia entre FRENTE, DIREITA, ESQUERDA e TRAS com
   probabilidade proporcional a $e^{M(s,a)/\tau}$.

Depois de agir e sentir, o marcador da ação de movimento é atualizado por diferença temporal, com
$\alpha = 0{,}5$ e $\gamma = 0{,}9$:

$$M(s,a) \leftarrow M(s,a) + \alpha\,[\,r + \gamma \max_{a'} M(s',a') - M(s,a)\,].$$

```java
public void aprender(String s, Acao acao, double recompensa, String proxima, boolean terminal) {
    if (!acao.ehMovimento()) return;              // RECOLHER é reflexo inato
    double[] valores = marcadores.valores(s);
    int i = acao.ordinal();                       // ordem de Acao.MOVIMENTOS
    double futuro = terminal ? 0 : marcadores.melhorValor(proxima);
    valores[i] += ALFA * (recompensa + GAMA * futuro - valores[i]);
}
```

O teste automático reproduz o exemplo do enunciado: uma colisão com marcador zerado leva o valor a
$0 + 0{,}5\,(-0{,}395 + 0{,}9 \cdot 0 - 0) = -0{,}1975$.

**Odometria e fim do episódio.** O robô conhece apenas a pose inicial devolvida por
`iniciarEpisodio` e a dimensão da matriz. A cada ação, gira conforme a ação relativa (inclusive
quando colide) e avança uma célula somente quando `ResultadoAcao.moveu` é verdadeiro. O episódio
termina no limite de 400 passos do servidor ou quando não resta nenhuma célula sabidamente livre e
não visitada. Num mapa conexo, isso garante cobertura total: um caminho até uma célula faltante
teria de passar por uma célula livre conhecida e ainda não visitada.

## Correspondência entre a teoria e o código

| Conceito de Damásio | Classe / método | Papel no robô |
|---|---|---|
| Homeostase, pontos de ajuste | `Corpo` (campos E, I, T) | variáveis a regular |
| Impulso / bem-estar | `Corpo.impulso()`, `bemEstar()` | distância à homeostase |
| Proto-self | `Corpo.retrato()` → `EstadoInterno` | mapeamento contínuo do corpo, publicado a cada passo |
| Self central | `Corpo.sentir()` | relaciona o evento ("colidi") à mudança do corpo e à recompensa |
| Emoção | `Emocao`, `Corpo.avaliarEmocao()` | programa de ação: muda τ e aciona a memória |
| Sentimento | `EstadoInterno.emocao` + `Monitor` | leitura do próprio estado e classificação do momento |
| Self autobiográfico | `MemoriaLocais` (odometria, `situacao`, `passoAteCelulaNova`) | memória dos locais usada na decisão |
| Reflexo inato | `Cerebro.decidir()` (camada 1) | recolher a pedra |
| Marcador somático | `Cerebro.aprender()`, `MarcadoresSomaticos` | valor afetivo de (situação, ação) |
| Memória de longo prazo | `ServicoMemoria.salvar()`, `carregar()` | leva o aprendizado para outro ambiente |

# Protocolo experimental

Todos os experimentos foram executados pela classe `execucao.Experimentos`, que sobe cada servidor
e cada robô em uma JVM separada. Toda a comunicação passa por Java RMI, e as métricas de passos,
colisões, células visitadas e pedras vêm de `encerrarEpisodio`.

1. **Treino:** 10 sementes × 30 episódios no ambiente A. Os marcadores persistem entre episódios.
   O corpo e a memória de locais são reiniciados a cada episódio. Ao fim de cada semente, os
   marcadores são salvos no ServidorMemoria com a chave `treinoA-sN`.
2. **Persistência:** o processo do ServidorMemoria é encerrado e iniciado de novo, e recarrega
   tudo do disco.
3. **Generalização:** em dois ambientes 6 × 6 diferentes (B e C), para cada semente, um robô
   **ingênuo** (marcadores zerados) e um robô **transferido** (que carrega `treinoA-sN` do
   ServidorMemoria), com a mesma semente aleatória. Cada um roda 10 episódios. O primeiro episódio
   é a comparação pedida no enunciado, e os seguintes mostram quanto tempo o ingênuo leva para
   alcançar o transferido.

```
Ambiente A (treino)   Ambiente B             Ambiente C
R . . # . .           . P . . # .            . . . P # .
. # . P . #           . # . P . .            # # . . . .
. . . # . .           . . # . # .            . P . # P .
P # . . . P           # . . . P .            . . . # . #
. . # . # P           . P # . . #            . # . . . .
. P . . . .           . . . P . R            R . P # . P
```

O ambiente B parte de (5,5) e o C parte de (5,0), ambos voltados ao norte, com obstáculos e
pedras em outras posições. B tem 29 células livres e C tem 28; os dois têm 5 pedras. O CSV de cada
episódio registra ambiente, condição, semente, episódio, passos, colisões, cobertura, células
visitadas e livres, pedras recolhidas e totais, revisitas, energia e integridade finais, motivo de
término, decisões deliberadas e passos vividos em cada emoção.

# Como se deu o aprendizado

## Curvas por episódio

```{=latex}
\begin{figure}[H]
\centering
\includegraphics[width=\textwidth]{../figuras/curvas_treino.png}
\caption{Treino no ambiente A: média entre as 10 sementes (linha) e $\pm 1$ desvio-padrão (faixa).}
\end{figure}
```

| Episódios | Passos | Colisões | Revisitas | Energia final |
|---|---|---|---|---|
| 1 | 205,0 ± 51,9 | 54,0 ± 22,3 | 118,0 ± 35,0 | 2,9 ± 7,2 |
| 1–5 | 107,2 ± 57,7 | 16,1 ± 21,8 | 58,1 ± 37,4 | 51,3 ± 31,7 |
| 6–10 | 66,3 ± 9,9 | 3,3 ± 1,7 | 30,0 ± 8,9 | 76,4 ± 13,5 |
| 16–20 | 66,6 ± 10,5 | 2,5 ± 1,7 | 31,1 ± 9,4 | 75,6 ± 15,1 |
| 26–30 | 66,0 ± 9,1 | 2,2 ± 1,6 | 30,8 ± 8,3 | 78,3 ± 10,6 |

Todos os 300 episódios terminaram com 100% de cobertura e as 5 pedras recolhidas, sempre por
exploração concluída e nunca pelo limite de 400 passos. O aprendizado aparece no custo para chegar
lá. No primeiro episódio, sem nenhuma marca, o robô colide em média 54 vezes e chega ao fim quase
sem energia: em 7 das 10 sementes, a energia final foi zero. Nos últimos cinco episódios, colide
cerca de 2 vezes e termina com 78 de energia. A melhora aconteceu em todas as sementes:

| Semente | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 |
|---|---|---|---|---|---|---|---|---|---|---|
| Colisões no ep. 1 | 37 | 76 | 104 | 59 | 47 | 44 | 29 | 34 | 55 | 55 |
| Colisões no ep. 30 | 3 | 3 | 0 | 2 | 2 | 1 | 3 | 3 | 5 | 7 |
| Passos no ep. 1 | 189 | 234 | 306 | 233 | 159 | 144 | 149 | 186 | 193 | 257 |
| Passos no ep. 30 | 75 | 71 | 48 | 68 | 68 | 61 | 59 | 71 | 83 | 81 |

A queda é rápida: quase toda a melhora ocorre nos cinco primeiros episódios. Depois, passos e
revisitas se estabilizam em torno de 66 e 31. Um limite inferior para a tarefa é de 33 ações: 28 movimentos para
visitar as 29 células e 5 coletas. A diferença vem de que a representação egocêntrica não contém
nenhuma informação sobre a rota global. Os marcadores ensinam o que fazer diante de uma vizinhança,
não o caminho mais curto pelo mapa A. Isso é coerente com o objetivo de transferência e é discutido
na Seção 7.

## Marcadores antes e depois do treino

Antes do treino, todos os marcadores valem zero. A tabela mostra algumas situações da semente 1
depois dos 30 episódios (31 situações aprendidas, de 81 possíveis):

| Situação | FRENTE | DIREITA | ESQUERDA | TRAS |
|---|---|---|---|---|
| `F=N D=B E=B A=V` (corredor à frente) | **+0,366** | −0,282 | −0,295 | +0,091 |
| `F=B D=N E=B A=V` | −0,232 | **+0,252** | −0,021 | +0,074 |
| `F=V D=B E=N A=V` | +0,032 | 0,000 | **+0,489** | +0,008 |
| `F=B D=B E=B A=V` (beco sem saída) | −0,329 | −0,296 | −0,296 | **−0,141** |
| `F=B D=V E=V A=N` | 0,000 | 0,000 | 0,000 | **+0,464** |

Juntando as tabelas das 10 sementes e classificando cada marcador não nulo pelo símbolo da direção
correspondente:

| Direção da ação leva a… | Marcadores | Média | Negativos |
|---|---|---|---|
| `B` (obstáculo ou borda) | 419 | −0,203 | 413 (98,6%) |
| `N` (célula nova) | 236 | +0,289 | 0 |
| `V` (célula visitada) | 422 | +0,031 | 166 (39,3%) |

O robô aprendeu sozinho três "sensações": avançar contra obstáculos é ruim (dor da colisão, queda
da integridade), ir para uma célula nova é bom (redução do tédio) e voltar a uma célula visitada é
quase neutro. Esta última tem um pequeno valor positivo porque, muitas vezes, é o único caminho para
alcançar células novas. Mesmo no beco sem saída, voltar é a opção menos ruim.

## Emoções em ação

```{=latex}
\begin{figure}[H]
\centering
\includegraphics[width=\textwidth]{../figuras/emocoes.png}
\caption{Passos vividos em cada emoção, por episódio (média). O total no alto de cada barra é o
número médio de passos do episódio.}
\end{figure}
```

No início do treino o robô passa a maior parte do tempo com **medo**: 66 dos 107 passos médios
dos episódios 1 a 5. As colisões derrubam a integridade, que se mantém abaixo de 60 por vários
passos. Com τ = 0,05, o medo faz o robô seguir com rigor os poucos marcadores que já tem. A
**angústia** apareceu em 12 episódios (11 deles entre os dois primeiros de cada semente), quando a energia caiu abaixo de 25, e levou o robô
a buscar células novas pela memória. No fim do treino, predominam **calma**, **tédio** e
**alegria**, e o medo ocupa 4 de 66 passos. O mesmo padrão se repete nos ambientes B e C: o robô
ingênuo vive quase todo o primeiro episódio com medo, e o transferido quase nunca. Trechos reais do
log do monitor (semente 1):

```
[treino-s1|A|ep01|p001] [COLISÃO] ESQUERDA: colisão, permanece em (0,0) voltado a OESTE
                        | E=98 I=75 T=0  | emoção=MEDO     bem-estar=-0.395 r=-0.395
[treino-s1|A|ep01|p002] [COLISÃO] DIREITA: colisão, permanece em (0,0) voltado a NORTE
                        | E=96 I=50 T=0  | emoção=MEDO     bem-estar=-0.790 r=-0.395
[treino-s1|A|ep01|p189]  DIREITA: moveu para (0,5) voltado a LESTE
                        | E=0 I=60 T=70  | emoção=ANGUSTIA bem-estar=-2.300 r=+0.330
[treino-s1|A|ep30|p004]  FRENTE: moveu para (2,0) voltado a SUL
                        | E=96 I=100 T=0 | emoção=ALEGRIA  bem-estar=-0.040 r=+0.190
[treino-s1|A|ep30|p022]  ESQUERDA: moveu para (5,1) voltado a OESTE
                        | E=88 I=60 T=50 | emoção=TEDIO    bem-estar=-1.220 r=-0.080
[treino-s1|A|ep30|p075] ===== FIM DO EPISÓDIO: ep30 passos=75 colisões=3
                        cobertura=29/29 (100%) pedras=5/5 =====
    Emoção     Passos   %
    CALMA          43   57.3
    ALEGRIA        11   14.7
    MEDO            3    4.0
    TEDIO          18   24.0
```

O primeiro passo do treino ilustra o self central e o marcador somático em ação. O robô vira à
esquerda contra a borda, a integridade cai de 100 para 75, a recompensa é −0,395 e o medo é
disparado. O marcador de ESQUERDA naquela situação passa de 0 para −0,1975. Na próxima vez em
que o robô estiver numa situação igual, essa ação já carrega uma "sensação ruim".

# Indagação 1: o aprendizado vale em outro ambiente?

> *"O aprendizado nesse ambiente em particular será válido também para um ambiente diferente de
> mesmas dimensões?"*

```{=latex}
\begin{figure}[H]
\centering
\includegraphics[width=\textwidth]{../figuras/transferencia.png}
\caption{Ambientes B e C: robô ingênuo (laranja) e robô que carrega os marcadores de A (azul).
Média de 10 sementes e $\pm 1$ desvio-padrão.}
\end{figure}
```

**Primeiro episódio no ambiente novo** (10 sementes, média ± desvio-padrão):

| Ambiente | Condição | Colisões | Passos | Revisitas | Energia final | Cobertura |
|---|---|---|---|---|---|---|
| B | ingênuo | 47,8 ± 15,5 | 210,1 ± 42,0 | 129,3 ± 34,0 | 5,0 ± 7,3 | 100% |
| B | transferido | **1,9 ± 1,5** | **65,9 ± 11,5** | **31,0 ± 10,7** | **72,2 ± 16,4** | 100% |
| C | ingênuo | 57,7 ± 19,9 | 200,1 ± 57,5 | 110,4 ± 48,4 | 6,8 ± 6,7 | 100% |
| C | transferido | **3,2 ± 1,7** | **69,8 ± 14,7** | **34,6 ± 14,5** | **77,5 ± 11,8** | 100% |

**Resposta: sim, em grande parte.** No primeiro episódio, o robô transferido reduziu as colisões em
96% no ambiente B e em 94% no C, e os passos em 69% e 65%. A vantagem não depende de sorte: nas 20
comparações pareadas (10 sementes × 2 ambientes), o transferido teve menos colisões e menos passos
que o ingênuo com a mesma semente. Mais ainda, o desempenho do transferido no primeiro episódio em
B (1,9 colisões e 65,9 passos) é praticamente o mesmo do fim do treino em A (2,2 e 66,0). O robô
ingênuo só alcança esse nível depois de 6 a 8 episódios no novo ambiente.

**O que se transferiu:** as associações afetivas entre relações locais e consequências corporais.
Avançar contra `B` é ruim, avançar para `N` é bom, voltar a `V` é quase neutro. Como a chave
egocêntrica descreve a vizinhança relativa, e não posições do mapa A, essas situações existem em
qualquer ambiente 6 × 6. O robô transferido também herda o equilíbrio emocional: quase não sente
medo no primeiro episódio, enquanto o ingênuo passa a maior parte do tempo com medo e termina sem
energia.

**O que não se transferiu:** o conhecimento do mapa. A posição das pedras, a localização dos
obstáculos e as rotas pertencem à memória de locais, que é reiniciada a cada episódio e não é
salva no ServidorMemoria. Em B e C o robô reconstrói o mapa pelos sensores. Também não há
otimização de rota global: o número de passos estabiliza em torno de 66 a 70, igual ao alcançado
em A, e não perto do limite inferior de 33 ações.

**Por quê, e até onde vale:** a transferência funciona porque o que importa para esta tarefa
(evitar bater e preferir o novo) depende apenas de regularidades locais, iguais em todos os
ambientes com as mesmas regras de sensores, ações e corpo. Há três limites:

- Situações nunca vividas em A (31 das 81 possíveis foram aprendidas) chegam zeradas a um ambiente
  novo e precisam ser aprendidas lá.
- Num ambiente com estrutura muito diferente, como corredores longos ou muitos becos, a
  distribuição de situações muda.
- Se as regras do corpo mudassem (por exemplo, uma colisão que não causa dano), os marcadores
  antigos deixariam de ser válidos.

Uma representação com coordenadas absolutas teria aprendido melhor o mapa A e transferido muito
menos.

# Indagação 2: aplicações além da robótica

> *"O algoritmo proposto por Damásio (Homeostase – Emoção Artificial) pode ser aplicado a outros
> problemas que não apenas a robótica?"*

**Sim, quando o problema tem a estrutura certa.** O modelo faz sentido quando existe:

- um **"corpo"**: um sistema com estado interno próprio, que o agente pode medir;
- **variáveis homeostáticas** com faixas desejáveis e pontos de ajuste definidos;
- **ações** que alteram essas variáveis, com consequências que aparecem com algum atraso;
- **situações recorrentes**, para que um marcador aprendido possa ser reaproveitado.

A recompensa deixa então de ser uma pontuação externa e passa a ser a redução do afastamento da
homeostase, como no aprendizado por reforço homeostático (KERAMATI; GUTKIN, 2014). As emoções
passam a ser modos globais de decisão, mais conservadores ou mais exploratórios, disparados pelo
estado do corpo.

## Exemplo 1 (sistemas distribuídos): autorregulação de um cluster de microsserviços

O "corpo" é o conjunto de réplicas de um serviço web. A ideia se alinha à computação autonômica,
que propõe sistemas capazes de se autogerenciar a partir de objetivos de alto nível
(KEPHART; CHESS, 2003).

| Variável homeostática | Ponto de ajuste / faixa |
|---|---|
| Uso médio de CPU | 60% (faixa 40–75%) |
| Latência p95 | ≤ 200 ms |
| Taxa de erros | 0% (tolerância de 1%) |
| Custo (réplicas ativas) | o mínimo que mantém as anteriores |

**Ações:** criar ou remover réplicas, redistribuir a carga, abrir um *circuit breaker* para uma
dependência instável, limitar a admissão de requisições.

**Emoções e efeitos:**

- **Medo**, quando há picos de erro ou *timeouts*: só ações já marcadas como seguras, com τ baixo,
  e nenhum experimento.
- **Angústia**, quando a capacidade está esgotada (CPU acima de 90%): busca deliberada de
  recursos, escalando de imediato.
- **Alegria**, quando o sistema se recupera: mantém a configuração com alguma abertura.
- **Tédio**, quando está ocioso e estável: experimenta reduzir réplicas para cortar custo.
- **Calma**: operação normal.

**Marcador somático:** o par (perfil de carga, ação) recebe um valor afetivo pela variação do
bem-estar que causou. Por exemplo, "escalar 2 réplicas com carga em subida e latência alta" fica
positivo, e "remover réplica às 9h de segunda-feira" fica negativo. Os marcadores podem ser
guardados num repositório, como o nosso ServidorMemoria, e compartilhados entre clusters do mesmo
serviço, o que é exatamente a indagação 1 aplicada a sistemas distribuídos.

## Exemplo 2: tutor inteligente adaptativo

O "corpo" é o estado da sessão de estudo de um aluno num sistema de ensino.

| Variável homeostática | Ponto de ajuste / faixa |
|---|---|
| Taxa de acertos recente | cerca de 70% (desafio adequado: nem fácil, nem frustrante) |
| Engajamento (tempo de resposta, abandono) | alto |
| Tempo desde a última novidade | baixo |

**Ações:** propor um exercício mais fácil ou mais difícil, mostrar uma dica, mudar de tópico,
sugerir uma pausa.

**Emoções e efeitos:**

- **Medo**, quando o aluno erra seguidamente e está perto de abandonar: volta a exercícios já
  dominados.
- **Tédio**, quando acerta tudo há muito tempo: aumenta a variação e introduz conteúdo novo.
- **Alegria**, quando o desempenho melhora: mantém a sequência.

**Marcador somático:** (tipo de exercício, perfil do momento) recebe valores aprendidos pela
variação do engajamento e da taxa de acertos.

## Limitações

O modelo **não se aplica ou não traz vantagem** nos seguintes casos:

- **Problemas sem estado interno** relevante, como uma consulta isolada ou um cálculo puro.
- **Problemas com solução exata e barata.** Ordenar uma lista ou achar um caminho mínimo num grafo
  conhecido se resolve com algoritmos clássicos, que são melhores.
- **Ambientes em que errar é inaceitável.** A exploração impulsionada pelo tédio pode causar
  indisponibilidade ou prejuízo real, o que exige restrições rígidas por fora do modelo.
- **Pontos de ajuste mal definidos.** Um peso mal escolhido no impulso (por exemplo, custo pesando
  demais) leva o agente a "regular" a variável errada.

O modelo também não garante política ótima. Ele produz um comportamento adaptativo e robusto, mas,
como mostrou a Seção 6, não necessariamente o mais eficiente.

# Divisão de tarefas e dificuldades

| Integrante | Papel | Responsabilidades |
|---|---|---|
| Júlio César | Ambiente | `ServidorAmbiente`, `ServicoAmbiente`, `Mapa`, `Sessao`: regras de movimento, sensores, sessões e concorrência; mapas B e C; seção de arquitetura |
| Gabriel Mallaguetti | Monitor, callback e memória | `Monitor`, `Notificador` (filas e remoção de monitores), `ServidorMemoria` e `ServicoMemoria` (persistência em disco); seção de callback e falhas |
| Kaic Magalhães | Corpo e emoções | `Corpo` (variáveis, impulso, recompensa), `Emocao` (efeitos e calibração); fundamentação teórica |
| Jefferson Silva | Cérebro | `MemoriaLocais` (odometria, busca em largura), `Cerebro` (camadas de decisão, softmax, aprendizado TD), `Robo`; codificação da situação |
| Gustavo Caldonho | Experimentos e integração | `Experimentos`, `Demonstracao`, `Testes`, README, análise dos dados, gráficos, indagações e integração do relatório |

**Dificuldades encontradas:**

- **Respeito ao contrato.** As primeiras versões das classes de dados, escritas a partir da
  descrição do enunciado, não coincidiam com o pacote `comum` oficial em construtores e campos.
  Com o pacote oficial, o código do grupo foi adaptado a ele, sem tocar no contrato, e a identidade
  dos arquivos passou a ser conferida por hash. As métricas que o `RelatorioEpisodio` não traz
  (revisitas, motivo de término) passaram a ser calculadas pelo robô.
- **Medo prolongado no primeiro episódio.** Com marcadores zerados, o robô colide muito no início,
  a integridade vai a zero e o medo domina por dezenas de passos. Em alguns episódios a energia
  chegou a zero. Isso não é um defeito: é o que torna as primeiras experiências tão marcantes, e é o
  que a transferência elimina.
- **Emoções indistinguíveis.** No modelo de referência, alegria e calma tinham o mesmo efeito, e
  medo e angústia também. Ajustamos τ e o uso da memória (Seção 4.2) para que cada uma das cinco
  emoções mude o comportamento.
- **Processos órfãos.** Ao interromper a demonstração no NetBeans, os servidores filhos
  continuavam ocupando a porta 1099. A solução (`util.Encerramento`) faz cada processo filho
  terminar quando a entrada padrão ligada ao processo pai se fecha.
- **Ordem do log.** Como o callback é assíncrono, as linhas do monitor podem aparecer um pouco
  depois das do robô. Para juntar ação e emoção na mesma linha, o monitor guarda a última ação de
  cada robô e a imprime junto com o evento `ESTADO` seguinte.

# Conclusão

O sistema atende à arquitetura pedida: quatro processos Java RMI, contrato inalterado, sessões
independentes, concorrência tratada, callback não bloqueante com remoção de monitores mortos,
parametrização completa e persistência do aprendizado em outro processo. O modelo homeostático
traduz os elementos centrais da teoria de Damásio em código: corpo, impulso, emoções com efeito
real, self central, self autobiográfico e marcador somático. O robô aprende, a partir apenas da dor
e do bem-estar do próprio corpo, a não avançar contra obstáculos e a preferir o desconhecido.
Esse aprendizado se transfere quase integralmente para ambientes que ele nunca viu, porque está
codificado em relações locais, e não no mapa.

# Referências

BECHARA, A.; DAMÁSIO, H.; TRANEL, D.; DAMÁSIO, A. R. Deciding advantageously before knowing the
advantageous strategy. *Science*, v. 275, n. 5304, p. 1293–1295, 1997.

CAÑAMERO, D. Modeling motivations and emotions as a basis for intelligent behavior. In:
INTERNATIONAL CONFERENCE ON AUTONOMOUS AGENTS, 1., 1997, Marina del Rey. *Proceedings*. New York:
ACM, 1997. p. 148–155.

COULOURIS, G.; DOLLIMORE, J.; KINDBERG, T.; BLAIR, G. *Sistemas distribuídos: conceitos e projeto*.
5. ed. Porto Alegre: Bookman, 2013.

DAMÁSIO, A. *O erro de Descartes: emoção, razão e o cérebro humano*. São Paulo: Companhia das
Letras, 1996.

DAMÁSIO, A. *O mistério da consciência*. São Paulo: Companhia das Letras, 2000.

DAMÁSIO, A. *Em busca de Espinosa: prazer e dor na ciência dos sentimentos*. São Paulo: Companhia
das Letras, 2004.

DAMÁSIO, A. *E o cérebro criou o homem*. São Paulo: Companhia das Letras, 2011.

DAMÁSIO, A. *A estranha ordem das coisas: as origens biológicas dos sentimentos e da cultura*. São
Paulo: Companhia das Letras, 2018.

KEPHART, J. O.; CHESS, D. M. The vision of autonomic computing. *Computer*, v. 36, n. 1,
p. 41–50, 2003.

KERAMATI, M.; GUTKIN, B. Homeostatic reinforcement learning for integrating reward collection and
physiological stability. *eLife*, v. 3, e04811, 2014.

MAN, K.; DAMÁSIO, A. Homeostasis and soft robotics in the design of feeling machines. *Nature
Machine Intelligence*, v. 1, p. 446–452, 2019.

ORACLE. *Java RMI Tutorial: An Overview of RMI Applications*. Disponível em:
<https://docs.oracle.com/javase/tutorial/rmi/>. Acesso em: 29 nov. 2026.
