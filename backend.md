# Backend e Benchmark — Hanafuda

Este documento descreve os dois módulos Java do repositório fora do aplicativo Android:

1. **`tomcat/` (`amews`)** — serviço web Jakarta EE 6.0 (Tomcat 10 / Ubuntu 24) para registro estatístico de partidas e consulta de ranking.
2. **`benchmark/`** — ambiente Java console para simulação em lote e avaliação comparativa entre agentes de Inteligência Artificial.

---

## 1. Serviço Web `amews` (`tomcat/`)

### Estrutura

```text
tomcat/
├── amews/
│   ├── pom.xml
│   └── src/main/
│       ├── java/amews/
│       │   ├── AMEWS.java         # Servlet HTTP (GET /survey.spring)
│       │   ├── DAO.java           # Inserção na tabela game e consulta na view v_ranking
│       │   ├── DAOConnect.java    # Conexão PostgreSQL via amews.properties
│       │   └── Survey.java        # Modelo JSON recebido do aplicativo Android
│       └── webapp/
│           ├── default.jsp
│           ├── META-INF/MANIFEST.MF
│           └── WEB-INF/
│               ├── web.xml        # Jakarta EE 6.0 (Tomcat 10)
│               └── classes/amews.properties.example
└── deploy/
    └── amews.war                  # WAR compilado sem credenciais embutidas
```

### Stack e Dependências

- **Java:** bytecode `--release 11` (compatível com JDK 11/17/21 no Ubuntu 24)
- **Servlet Container:** Apache Tomcat 10+ (**Jakarta EE 6.0** — `jakarta.servlet-api 6.0.0`, `provided`)
- **Banco de Dados:** PostgreSQL (`org.postgresql:postgresql:42.7.12`)
- **Serialização JSON:** Gson (`com.google.code.gson:gson:2.11.0`)

### Endpoint e Contrato

- **Rota:** `GET /amews/survey.spring?json=<URL_ENCODED_JSON>`
- **Comportamento:** desserializa o JSON em `Survey`, grava o registro na tabela `game` e retorna em texto puro (`text/plain; charset=UTF-8`) a posição do jogador obtida em `select position from v_ranking where playername=?`. Sem o parâmetro `json`, responde `0` (`200 OK`).

### Configuração de Credenciais (`amews.properties`)

Por segurança, o arquivo `amews.properties` **não é versionado** neste repositório público (apenas o template `amews.properties.example`). Em tempo de execução, `DAOConnect` procura o arquivo nesta ordem:

1. Propriedade JVM `-Damews.properties=/caminho/amews.properties` ou variável de ambiente `AMEWS_PROPERTIES=/caminho/amews.properties` *(recomendado em produção para sobreviver a redeploys do `.war`)*.
2. Fallback no classpath do WAR: `WEB-INF/classes/amews.properties`.

Formato esperado:

```properties
db.servidor=localhost
db.base=amews
db.usuario=amews
db.senha=<SENHA_DO_BANCO>
```

### Como compilar o `amews.war`

**Via Maven (recomendado):**

```bash
cd tomcat/amews
mvn clean package
cp target/amews.war ../deploy/amews.war
```

*(O `.war` gerado não inclui `amews.properties`, apenas `amews.properties.example`, podendo ser versionado com segurança em `tomcat/deploy/amews.war`.)*

### Deploy no Ubuntu 24 com Tomcat 10

```bash
# 1. Copiar o WAR para o Tomcat 10
sudo cp amews.war /var/lib/tomcat10/webapps/amews.war

# 2. Aguardar a descompactação e configurar as credenciais reais
cd /var/lib/tomcat10/webapps/amews/WEB-INF/classes
sudo cp amews.properties.example amews.properties
sudo nano amews.properties   # preencher db.senha
sudo chown tomcat:tomcat amews.properties
sudo chmod 640 amews.properties

# 3. Reiniciar o Tomcat 10 e testar
sudo systemctl restart tomcat10
curl -i "http://localhost:8080/amews/survey.spring"
```

---

## 2. Aplicativo `benchmark/` (Avaliação de Agentes de IA)

### Propósito

O módulo `benchmark/` executa baterias automatizadas de partidas entre diferentes combinações de agentes de IA do Hanafuda (sem interface gráfica), registrando vitórias, pontuações, combos formados e estatísticas agregadas em arquivos CSV para análise experimental.

### Estrutura

```text
benchmark/
├── main/main/
│   └── Program.java                      # Ponto de entrada (execução dos experimentos)
└── src/br/gpca/hanafuda/
    ├── kernel/                           # Motor de regras, baralho, mesa, placar e estatísticas
    │   ├── GameController.java
    │   ├── GameStatistics.java
    │   ├── GlobalGameStatistics.java
    │   └── ...
    ├── players/                          # Agentes de IA avaliados
    │   ├── RandomPlayer.java
    │   ├── GreedyPlayer.java
    │   ├── ShikoGreedyPlayer.java
    │   ├── NanatanGreedyPlayer.java
    │   ├── ExpectiMinimaxPlayer.java
    │   ├── AdvancedPlayer.java
    │   └── CustomPlayer.java
    └── external/                         # Saída em console e exportação CSV
        ├── ConsoleWriter.java
        ├── CSVModule.java
        └── WriteFile.java
```

### Como compilar e executar via terminal

A partir da raiz do repositório (com JDK 11+ / JDK 17):

```powershell
# Compilar para pasta temporária out/
New-Item -ItemType Directory -Force -Path benchmark\out | Out-Null
$sources = Get-ChildItem -Path benchmark\src, benchmark\main -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac --release 11 -d benchmark\out $sources

# Executar o benchmark
java -cp benchmark\out main.Program
```

No Linux/macOS:

```bash
mkdir -p benchmark/out
javac --release 11 -d benchmark/out $(find benchmark/src benchmark/main -name "*.java")
java -cp benchmark/out main.Program
```

---

> Para o aplicativo Android, consulte [debug.md](debug.md) e [deploy.md](deploy.md). Para as regras e combos do jogo, consulte [tutorial.md](tutorial.md).
