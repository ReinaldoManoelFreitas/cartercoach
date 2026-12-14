# Carter Coach (Google TV)

App pessoal de treino em casa para a TV, controlado 100% pelo D-pad do controle remoto.
Os exercícios vêm de quatro vídeos de treino em casa escolhidos pelo usuário (cardio em pé, sem
equipamento, por tempo); os saltos ficam bloqueados enquanto o IMC estiver acima de 35.
Avaliação por fotos com o Claude, plano em trilhas de 6 níveis (0 a 5), player de treino
com cronômetro e descanso, e acompanhamento de progresso. Tudo fica guardado só na TV.

> **Segurança.** Antes de começar, fale com seu médico. Pare imediatamente se sentir dor no
> peito, tontura, falta de ar desproporcional ou dor articular aguda. Enquanto o IMC estiver
> acima de 35, o app não usa saltos, burpees, pliometria nem exercícios de alto impacto.
> A análise das fotos é uma **estimativa visual, não um diagnóstico médico**.

## Requisitos para compilar

- Android Studio (o JDK embutido dele, `jbr`, é usado pelo Gradle).
- Android SDK com a plataforma `android-37.1` e build-tools 36.1.0 (o Android Studio instala o que faltar).
- `local.properties` com o caminho do SDK, por exemplo `sdk.dir=C\:\\Android\\Sdk`.

Versões: AGP 9.5.3, Gradle 9.9.4 (wrapper), Kotlin 2.5.0, minSdk 28, targetSdk 36.

## Compilar e testar

No PowerShell, na pasta do projeto:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
```

```powershell
.\gradlew.bat assembleDebug
```

```powershell
.\gradlew.bat test
```

O APK fica em `app\build\outputs\apk\debug\app-debug.apk`.

## Instalar na TV (TCL Google TV)

1. Na TV: **Configurações → Sistema → Sobre → Build do Android TV OS**, aperte OK 7 vezes
   para ativar as **Opções do desenvolvedor**.
2. Em **Configurações → Sistema → Opções do desenvolvedor**, ligue **Depuração USB** (ou
   **Depuração por rede/ADB**).
3. Veja o IP da TV em **Configurações → Rede e Internet** (exemplo: `192.168.0.50`).
4. No computador (mesma rede Wi-Fi), com o `adb` do SDK (`C:\Android\Sdk\platform-tools`):

```powershell
adb connect 192.168.0.50:5555
```

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Na primeira conexão a TV pergunta se autoriza a depuração: aceite. Em algumas versões do
Google TV a depuração sem fio usa pareamento (`adb pair IP:PORTA` com o código mostrado na TV)
e a porta muda; use a que a TV mostrar. O app aparece na linha de apps como **Carter Coach**.

## Configurar a chave da API do Claude

A chave nunca fica no código nem no repositório. Ela é guardada criptografada
(EncryptedSharedPreferences) só na TV.

1. Abra **Configurações** no app.
2. Escolha uma forma:
   - **Digitar:** selecione o campo, aperte OK, digite com o teclado da TV, confirme e
     aperte **Salvar chave**.
   - **Pelo celular:** aperte **Colar pelo celular**, leia o QR code com o celular (mesma rede
     Wi-Fi), cole a chave no campo "Chave da API" da página e toque em **Enviar**.
3. **Desligue o Modo demonstração.** No APK de debug ele vem ligado: a análise usa uma resposta
   de exemplo, sem internet e sem custo. Com ele desligado, cada análise chama a API de verdade
   (e é cobrada na sua conta da Anthropic).
4. O modelo padrão é `claude-sonnet-5-5` e pode ser trocado no campo **Modelo**.

## Fluxo de uso

1. **Primeira abertura:** aviso médico e sinais para parar → dados (altura, peso, idade,
   lesões, equipamentos, dias e minutos por treino). Um plano padrão de nível 0 já é criado.
2. **Avaliação por fotos:** a TV mostra um QR code. No celular, tire ou escolha as fotos de
   frente, lateral e costas (a página reduz as fotos antes de enviar). Quando as 3 aparecerem
   na TV, aperte **Analisar**.
3. **Resultado:** análise visual, nível por trilha, alertas. O plano gerado pela IA passa pelo
   validador do app (exercício existe no catálogo, sem impacto com IMC > 35, equipamento
   disponível, volume razoável). Se não passar, o app usa o plano padrão do nível.
4. **Plano → Treinar:** player com fonte grande, cronômetro, séries, descanso com contagem
   regressiva e bipe, botões **Pular exercício**, **Mais fácil** e **Concluir série**, e RPE
   de 1 a 10 no fim.
5. **Progressão:** sobe de nível numa trilha ao completar as séries com RPE ≤ 7 em 2 sessões
   seguidas; desce com RPE ≥ 9 ou usando "Mais fácil" 2 vezes.
6. **Como fazer:** todo exercício do catálogo tem uma animação (bonequinho desenhado pelo
   próprio app, sem internet) e um passo a passo para quem nunca fez. Ela aparece no player
   ao lado do exercício, em cada linha do Plano ("ver como fazer") e no menu
   **Como fazer os exercícios**, que lista tudo por trilha.
7. **Progresso:** peso ao longo do tempo e testes de força (flexões inclinadas, segundos de
   prancha, agachamentos). A cada 4 semanas o app lembra de refazer as fotos.

## Privacidade

- As fotos ficam só na memória interna do app na TV (`files/fotos`) e só saem dela para a
  API do Claude (`api.anthropic.com`), quando você aperta Analisar com o modo demonstração
  desligado. Não há analytics, nuvem, login nem anúncios. O backup do Android está desligado.
- A página do celular só funciona na rede local e exige o código (token) aleatório do QR,
  que muda toda vez que a tela abre. O servidor só fica ligado enquanto a tela de
  Avaliação (ou o QR de Configurações) estiver aberta.
- **Apagar fotos** na tela de Avaliação remove as fotos da TV.

## Emulador

O app foi testado no emulador "Google TV 1080p" (API 36). No emulador o IP mostrado no QR
(`10.0.2.15`) não é acessível pelo celular. Para testar a página no computador:

```powershell
adb -e forward tcp:18080 tcp:8080
```

e abra `http://127.0.0.1:18080/?t=<token mostrado na TV>`.

## Estrutura

- `domain/`: catálogo de exercícios e trilhas, regra de progressão, plano padrão, validador,
  prompt e schema JSON, processamento da resposta (com 1 nova tentativa se o JSON vier inválido).
- `api/`: cliente HTTPS da API de Mensagens do Claude (OkHttp) e o mock usado nos testes e no
  modo demonstração.
- `server/`: servidor Ktor embutido, página do celular e QR code (ZXing).
- `data/`: Room (histórico), fotos e configurações criptografadas.
- `ui/`: telas em Compose for TV; `ui/animacao/` tem as animações e o passo a passo de cada exercício.

Dependências: AndroidX, Compose for TV, Ktor, OkHttp, kotlinx.serialization, Room, ZXing e
Security-crypto. Ferramentas só de compilação/teste: KSP (gera o código do Room) e JUnit
(testes unitários); nenhuma delas vai para o APK.

Os testes unitários (`app/src/test`) usam apenas a resposta mock: nenhum teste chama a API real.
