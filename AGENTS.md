# AGENTS.md: Carter Coach

Este é o guia para qualquer agente de código (ou pessoa) que for mexer neste projeto. Leia inteiro
antes de alterar algo. O `README.md` é o manual do usuário; este arquivo é a configuração e as regras.

## O que é

App Android pessoal de treino em casa para a TV do Reinaldo (SEMP TCL 50P635, Google TV, API 30),
controlado 100% pelo D-pad do controle remoto. Um único usuário, sem login.

- Avaliação por fotos (frente, lateral, costas) enviadas pelo celular via QR code para um servidor
  local na TV. A análise é feita pela API do Claude.
- Plano de 4 semanas em 5 trilhas com níveis de 0 a 5, validado pelo app.
- Player de treino com timer, "Mais fácil", RPE e progressão automática de nível.
- Animação (bonequinho desenhado em Canvas) e passo a passo para cada exercício.
- Progresso: histórico, medidas e gráfico de peso, tudo local (Room).

## Ambiente de build (Windows desta máquina)

| Item | Valor |
|---|---|
| Android SDK | `C:\Android\Sdk` (não usar `%LOCALAPPDATA%`) |
| JDK | JBR do Android Studio (Java 25): `C:\Program Files\Android\Android Studio\jbr` |
| Gradle | 9.9.4 (wrapper) |
| AGP | 9.5.3, com Kotlin embutido (não existe plugin `kotlin-android`) |
| Kotlin | 2.5.0 · KSP 2.3.15 |
| compileSdk | 37.1 (`release(37) { minorApiLevel = 1 }`), exigido pelas bibliotecas |
| targetSdk / minSdk | 36 / 28 |
| Java bytecode | 17 |
| Emulador | AVD `CarterTV` (Google TV x86_64, API 36, 1080p) |

Comandos (PowerShell):

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew test assembleDebug lintDebug
```

No Git Bash: `JAVA_HOME='/c/Program Files/Android/Android Studio/jbr' ./gradlew test assembleDebug lintDebug`
e `MSYS_NO_PATHCONV=1` antes de comandos `adb` com caminhos `/sdcard`.

- APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Resultados dos testes: `app/build/test-results/testDebugUnitTest/*.xml`.
- Lint: `app/build/reports/lint-results-debug.sarif`. O `abortOnError` está desligado.
- `sdkmanager.bat` quebra argumentos com `;`. Para instalar pacotes do SDK, use
  `android.exe --sdk=C:\Android\Sdk sdk install '...'`, e só com autorização.

## Instalação

- **Emulador:** `adb -e install -r app\build\outputs\apk\debug\app-debug.apk`. Para testar o
  servidor do celular, use `adb -e forward tcp:18080 tcp:8080`.
- **TV física:** `adb connect 192.168.1.6:5555` (rede Reinaldo_5G, IP por DHCP, pode mudar), depois
  `adb -s 192.168.1.6:5555 install -r ...`. Este PC (cabo, 192.168.1.2) já está autorizado na TV.
  Só conecte ou instale na TV quando o Reinaldo pedir.
- Use sempre `install -r`, para manter os dados. O build debug começa com o **Modo demonstração**
  ligado, que usa a resposta mock e não gera custo.

## Dependências (lista fechada)

Só são permitidas: AndroidX, Compose for TV (`androidx.tv:tv-material`), Ktor (servidor CIO),
OkHttp, kotlinx.serialization, Room, ZXing core e Security-crypto. KSP e JUnit entram apenas como
ferramentas de build e teste. As versões ficam em `gradle/libs.versions.toml`.
**Qualquer outra dependência exige autorização do Reinaldo.**

## Estrutura

```
app/src/main/java/com/cartercoach/tv/
  CarterApp.kt          contêiner de dependências; na abertura troca planos com exercícios removidos
  MainActivity.kt       navegação por pilha de telas (Tela.*)
  api/ClaudeApi.kt      chamada HTTP à API (OkHttp), saída estruturada, mensagens de erro amigáveis
  data/                 Room (Banco.kt), Repositorio, Configuracoes (EncryptedSharedPreferences), Fotos
  domain/               Catalogo, Modelos, PlanoPadrao, ValidadorPlano, Progressao (RegraProgressao),
                        AjusteSessao, PromptCoach + Seguranca, SchemaResposta, RespostaMock, Analise
  server/               servidor Ktor na porta 8080 (página do celular, envio de fotos e da chave), QR code
  ui/animacao/          Boneco (cinemática), BonecoAnimado (Canvas), Demonstracoes (poses e passo a passo)
  ui/componentes/       botões e cartões para D-pad
  ui/telas/             Onboarding, Inicio, Avaliacao, Resultado, Plano, Player, ComoFazer/Biblioteca,
                        Progresso, Configuracoes
app/src/test/...        DominioTest, ClaudeApiTest, DemonstracoesTest (JUnit, sem Android)
backup/src-antes-dos-videos.zip   código antes da troca do catálogo (14/12/2026)
```

## API do Claude

- Endpoint `https://api.anthropic.com/v1/messages`, chamado via OkHttp, com `output_config` e o
  JSON Schema de `SchemaResposta`.
- Modelo padrão `claude-sonnet-5-5`, que pode ser trocado em Configurações.
- A chave fica só em EncryptedSharedPreferences. Ela é digitada na TV ou colada pela página do
  celular, e nunca vai para o código, logs ou repositório.
- **Nunca faça chamadas reais à API** em testes ou verificações, porque custam dinheiro. Use o
  `MockCoachApi` ou o `RespostaMock`. Uma chamada real só com autorização explícita.
- A resposta passa por parse estrito e pelo `ValidadorPlano`. Se o plano for inválido ou inseguro,
  o app usa o `PlanoPadrao`. Se o JSON for inválido, tenta uma vez de novo e depois mostra erro amigável.

## Catálogo de exercícios

Desde 14/12/2026 todos os planos usam **somente** exercícios destes quatro vídeos escolhidos pelo
Reinaldo (cardio em pé, sem equipamento, por tempo):

- youtube.com/watch?v=aOX4FnByh80 (Zanon Macedo, treino 40+)
- youtube.com/watch?v=zVObPshjwr8 e youtube.com/watch?v=_iRmFwh3KlU (You1stlondon, Tabata)
- youtube.com/watch?v=-Dbydlf6iVI (Renan Gonçalves, HIIT 30 min)

Como o catálogo está organizado:

- **Exercícios:** são 40 em `domain/Catalogo.kt`, todos com `Medida.SEGUNDOS`.
- **Tempos:** trabalho e descanso de 30/30 nos níveis 0 e 1, 40/20 nos níveis 2 e 3 e 45/15 nos níveis 4 e 5.
- **Trilhas:** as chaves `empurrar`, `puxar`, `pernas`, `core` e `habilidades` são as do JSON e
  do banco, e **não devem mudar**. Os rótulos na tela são "Braços e socos", "Ombros e costas",
  "Pernas", "Abdômen" e "Cardio e coordenação".
- **Aquecimento:** `marcha_lugar` não é exercício principal (`principal = false`). Toda sessão começa com ele.
- **Novos exercícios:** só entram se vierem desses vídeos ou de um pedido do Reinaldo. Cada um
  precisa de uma `Demonstracao` em `ui/animacao/Demonstracoes.kt`, porque o teste exige uma para
  todo id do catálogo.

## Regras de segurança (obrigatórias)

1. **IMC > 35 (`IMC_LIMITE_IMPACTO`):** nenhum salto, burpee, pliometria ou exercício de impacto
   `ALTO`. Todo exercício `ALTO` tem `regressaoId` para uma versão sem salto. O `ValidadorPlano`,
   o `AjusteSessao` e o `Catalogo.disponivel` aplicam essa regra.
2. **Análise das fotos:** é estimativa visual e **nunca** diagnóstico médico. Ela nunca nomeia doenças.
3. **Avisos fixos:** o aviso médico e os sinais para parar ficam em `Seguranca` (`PromptCoach.kt`)
   e aparecem no app.
4. **Fotos:** ficam na TV e só vão para a API do Claude. As fotos pessoais do Reinaldo nunca são
   enviadas a outro serviço.
5. **Limites do validador:** no máximo 1 nível acima da trilha, 1 a 6 séries, 5 a 1800 s,
   descanso de 15 a 300 s, até 10 exercícios por sessão e até `diasPorSemana` sessões por semana.

## Animações

- O boneco está numa caixa de 100 × 100, com y para baixo e o chão em y = 92.
- Medidas: tronco 24, braço 13 + 12, perna 17 + 17.
- `Quadro` guarda o quadril, o ângulo do tronco e os alvos de mãos e pés. A cinemática inversa de
  2 ossos posiciona cotovelos e joelhos.
- `frente = true` desenha o boneco visto de frente: os membros são espelhados e os dois lados têm a mesma cor.
- Os testes de `DemonstracoesTest` exigem quatro coisas. Os membros mantêm o comprimento. Mãos e
  pés alcançam o alvo nas poses-chave, exceto nos exercícios da lista `noAr`. Nenhuma junta fica
  abaixo do chão. Toda demonstração tem 3 ou mais passos e uma linha de atenção.
- Mão até 25 do ombro e pé até 34 do quadril. Alvos mais longe que isso fazem o teste falhar.

## Como trabalhar aqui

- **Idioma:** código, textos da interface e mensagens em português do Brasil.
- **Escopo:** faça só o que foi pedido, sem refatorar ou ampliar o escopo. Não adicione login,
  nuvem, recursos sociais ou anúncios.
- **Pedir antes de:** instalar SDKs, JDKs ou ferramentas; `adb connect` ou instalação na TV
  física; chamada real à API; adicionar dependências; qualquer ação irreversível.
- **Erros de build:** se o mesmo erro persistir depois de 3 tentativas de correção, pare e relate.
- **Antes de entregar:** rode `test assembleDebug lintDebug`, sem falhas nos XML de teste. Confira
  no emulador com o D-pad: o foco precisa estar sempre visível e a tecla Voltar precisa funcionar.
- **Navegação:** toda tela nova precisa ter foco inicial (`focoInicial`) e funcionar só com o D-pad.
- **Projeto sem git:** antes de mudanças grandes, faça um backup em `backup/`.
