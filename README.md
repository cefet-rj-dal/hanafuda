<div align="center">

<img src="android/app/src/main/res/drawable-hdpi/icone.png" width="110" alt="Hanafuda Logo" />

# Hanafuda

**Jogo tradicional de cartas japonesas para Android com agentes de Inteligência Artificial**

Desenvolvido pelo **Data Analytics Lab (DAL) — UFCIRJ** *(anteriormente GPCA / CEFET-RJ)*

[![Google Play](https://img.shields.io/badge/Google%20Play-Download-34A853?style=for-the-badge&logo=google-play&logoColor=white)](https://play.google.com/store/apps/details?id=br.gpca.hanafuda.android)
[![Android](https://img.shields.io/badge/Android-API%2024--36-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#stack-técnico)
[![Java](https://img.shields.io/badge/Java-11-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](#stack-técnico)
[![License](https://img.shields.io/badge/License-Apache%202.0-081B6B?style=for-the-badge)](LICENSE)

<br />

<p>
  <img src="android/app/src/main/res/drawable-hdpi/card0.jpg" width="66" alt="Matsu" />
  <img src="android/app/src/main/res/drawable-hdpi/card4.jpg" width="66" alt="Umê" />
  <img src="android/app/src/main/res/drawable-hdpi/card8.jpg" width="66" alt="Sakura" />
  <img src="android/app/src/main/res/drawable-hdpi/card24.jpg" width="66" alt="Inochichi" />
  <img src="android/app/src/main/res/drawable-hdpi/card36.jpg" width="66" alt="Shika" />
  <img src="android/app/src/main/res/drawable-hdpi/card20.jpg" width="66" alt="Tchô" />
  <img src="android/app/src/main/res/drawable-hdpi/card28.jpg" width="66" alt="Boozu" />
  <img src="android/app/src/main/res/drawable-hdpi/card40.jpg" width="66" alt="Amê" />
  <img src="android/app/src/main/res/drawable-hdpi/card44.jpg" width="66" alt="Kiri" />
</p>

[📥 Baixar no Google Play](https://play.google.com/store/apps/details?id=br.gpca.hanafuda.android) · [📖 Tutorial Ilustrado](tutorial.md) · [🛠️ Guia de Debug](debug.md) · [🚀 Guia de Deploy](deploy.md) · [⚙️ Backend & Benchmark](backend.md)

</div>

---

## Sobre o Projeto

O **Hanafuda** (*"cartas de flores"*) é um clássico jogo de cartas japonês com baralho de **48 cartas** divididas em **12 famílias** (meses do ano). Este projeto implementa a variante tradicional nipo-brasileira de 600 pontos — com regras completas de pontuação, carta especial **Amê (bicho-papão)** e todos os combos clássicos (**Shikô**, **Nanatã**, **Inô-Shika-Tchô**, **Oozan**, **Cosan**, **Teppô**, **Aotã**, **Acatã**, **Nizoro** e **Famílias**).

Além do aplicativo Android gratuito e sem anúncios, o repositório reúne o motor de jogo em Java e um ambiente de pesquisa e *benchmark* para avaliação de agentes de Inteligência Artificial em jogos com informação imperfeita e estocasticidade.

### Principais Recursos

- **Regras completas do Hanafuda tradicional:** partidas de 8 rodadas, 4 faixas de pontuação (`50`, `10`, `Faixas`, `00`), função especial do *Amê* e exibição em tempo real dos combos formados.
- **Layout responsivo em tela única (v3.0+):** adaptação proporcional para diferentes tamanhos de tela e suporte nativo a *edge-to-edge* no **Android 15 e 16 (API 36)**.
- **Múltiplos oponentes de IA:** de estratégias aleatórias e gulosas até agentes baseados em **ExpectiMinimax** e heurísticas especializadas em combos.
- **100% em Português (Brasil):** interface, placar, combos e telas de resultado localizadas para `pt-BR`.
- **Gratuito e sem anúncios:** desenvolvido com propósito educacional e de pesquisa científica.

---

## Onde Baixar

O aplicativo oficial está disponível gratuitamente na Google Play Store:

- **Google Play:** [Hanafuda (`br.gpca.hanafuda.android`)](https://play.google.com/store/apps/details?id=br.gpca.hanafuda.android)
- **Página do desenvolvedor:** [Data Analytics Lab — Google Play](https://play.google.com/store/apps/developer?id=Data+Analytics+Lab)
- **Requisitos:** Android 7.0 (API 24) ou superior.

---

## Como Jogar

Consulte o **[Tutorial Ilustrado (`tutorial.md`)](tutorial.md)** na raiz do repositório — com todas as 48 cartas, valores, a regra do *Amê* e a tabela visual completa de combos.

---

## Agentes de Inteligência Artificial

O núcleo do jogo (`br.gpca.hanafuda.kernel`) desacopla as regras da tomada de decisão, permitindo plugar diferentes estratégias em `android/app/src/main/java/br/gpca/hanafuda/players/`:

| Agente | Estratégia |
| :--- | :--- |
| `RandomPlayer` | Escolha aleatória entre jogadas válidas (*baseline*) |
| `GreedyPlayer` | Maximização imediata de pontos das cartas capturadas |
| `ShikoGreedyPlayer` | Heurística gulosa priorizando cartas do combo **Shikô** |
| `NanatanGreedyPlayer` | Heurística gulosa priorizando faixas para **Nanatã** |
| `ShikoNanatanGreedyPlayer` | Heurística combinada para **Shikô** e **Nanatã** |
| `ExpectiMinimaxPlayer` | Busca em árvore **ExpectiMinimax** modelando a incerteza do monte e da mão adversária |
| `AdvancedPlayer` | Estratégia avançada combinando avaliação de combos, bloqueio defensivo e heurísticas |
| `CustomPlayer` | Agente parametrizável para experimentos e *benchmarks* |

---

## Estrutura do Repositório

```text
hanafuda/
├── android/                 # Aplicativo Android nativo (Java + Gradle)
│   ├── app/src/main/java/
│   │   ├── br/gpca/hanafuda/android/   # Activities, Adapters e ResponsiveLayoutHelper
│   │   ├── br/gpca/hanafuda/kernel/    # Motor de regras, cartas, combos e placar
│   │   └── br/gpca/hanafuda/players/   # Agentes de Inteligência Artificial
│   └── app/src/main/res/               # Layouts responsivos e baralho completo (48 cartas)
├── benchmark/               # Ambiente de simulação e avaliação comparativa entre IAs (Java)
├── tomcat/                  # Serviço web amews para Tomcat 10 (Jakarta EE / Ubuntu 24)
│   ├── amews/               # Código-fonte Maven (pom.xml + src/)
│   └── deploy/              # amews.war pronto para deploy (sem credenciais embutidas)
├── tutorial.md              # Tutorial ilustrado completo de regras e combos
├── debug.md                 # Guia de execução no emulador e depuração (VS Code / CLI)
├── deploy.md                # Guia de build assinado (.aab), Tomcat 10 e publicação
├── backend.md               # Documentação do webservice Tomcat 10 (amews) e benchmark de IAs
└── LICENSE                  # Apache License 2.0
```

---

## Stack Técnico

| Componente | Versão |
| :--- | :--- |
| **Linguagem** | Java 11 (build com JDK 17) |
| **Gradle Wrapper** | `8.11.1` |
| **Android Gradle Plugin (AGP)** | `8.9.1` |
| **Android SDK** | `compileSdk 36` · `targetSdk 36` (Android 16) · `minSdk 24` |
| **Distribuição** | Android App Bundle (`.aab`) com *Google Play App Signing* |

---

## Desenvolvimento e Publicação

- **Executar e depurar localmente:** siga o guia em **[`debug.md`](debug.md)** (emulador Android, `adb`, compilação `assembleDebug` e depuração JDWP).
- **Gerar release e publicar na Play Store:** siga o guia em **[`deploy.md`](deploy.md)** (assinatura via repositório privado de credenciais, `bundleRelease` e checklist do Google Play Console).
- **Webservice Tomcat 10 e Benchmark de IAs:** consulte **[`backend.md`](backend.md)** (`tomcat/amews`, `tomcat/deploy/amews.war` e `benchmark/`).

> **Dica para uso com assistente de IA:** inicie o emulador conforme [`debug.md`](debug.md) e peça: *"leia o `debug.md` e rode o app comigo"*.

---

## Histórico do Projeto

| Período | Marco |
| :--- | :--- |
| **2014 – 2015** | Concepção acadêmica no **GPCA / CEFET-RJ**, primeira versão Android publicada na Google Play Store e motor de regras em Java. |
| **2016 – 2018** | Expansão dos agentes de IA (*ExpectiMinimax*, heurísticas de combos), suíte `Benchmark` e coleta estatística acadêmica (`amews`). |
| **2024** | Atualização de compatibilidade para Android 14 (API 34) e manutenção de segurança das dependências. |
| **2026 (v3.0.x)** | Modernização completa para **Android 16 (API 36)**, **Gradle 8.11.1 / AGP 8.9.1**, novo layout responsivo em tela única com suporte *edge-to-edge*, exibição de combos em tempo real, tradução completa `pt-BR` e migração para **Google Play App Signing** (`.aab`). |

---

## Desenvolvedores, Pesquisa e Instituição

Projeto desenvolvido no **Data Analytics Lab (DAL) — UFCIRJ** *(anteriormente GPCA — CEFET/RJ)*.

### Desenvolvimento do Aplicativo (Hanafuda / Amê)
- **Desenvolvimento inicial:** Ana Beatriz Cruz, Sabrina Serique, Leonardo Preuss e Eduardo Ogasawara.
- **Evolução e versões posteriores:** Gabriel Neves Maia e Giovanni Alves.
- **Avaliação de estratégias de IA (TCC — Tsuki):** Ana Carolina Sá Coelho da Silva.

### Pesquisa Científica e Publicações
- **Artigo no ACM SAC 2015 (*Amê*):** coautoria dos pesquisadores e professores **João Quadros**, **Uéverton Souza**, **Angélica Ogasawara**, **Eduardo Bezerra** e **Eduardo Ogasawara** — DOI: [`10.1145/2695664.2695734`](https://doi.org/10.1145/2695664.2695734).

### Laboratório
- **Data Analytics Lab (DAL):** [GitHub Organization (`cefet-rj-dal`)](https://github.com/cefet-rj-dal) · Coordenação: Prof. Dr. **Eduardo Ogasawara** ([GitHub](https://github.com/eogasawara)).

---

## Licença

Distribuído sob a licença **Apache License 2.0**. Consulte o arquivo [`LICENSE`](LICENSE) para mais detalhes.
