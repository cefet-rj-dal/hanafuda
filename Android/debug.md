# Guia de Execução e Debug — Hanafuda Android

Este documento descreve como iniciar o emulador Android, compilar, instalar, executar e depurar o aplicativo **Hanafuda** (`br.gpca.hanafuda.android`) diretamente pelo terminal / VS Code no Windows.

---

## Ambiente configurado

- **JDK 17 (obrigatório para Gradle 8.11.1 / AGP 8.9.1):**
  `C:\Users\eduar\AppData\Local\Programs\jdk-17\jdk-17.0.21.1+2`
- **Android SDK:**
  `C:\Users\eduar\AppData\Local\Android\Sdk`
- **Android CLI:**
  `C:\Users\eduar\AppData\AndroidCLI\android.exe`
- **AVDs (Emuladores):**
  `medium_phone` e `small_phone`
- **APK de debug gerado:**
  `Android\app\build\outputs\apk\debug\app-debug.apk`

> **Dica:** para facilitar os comandos no PowerShell, você pode definir atalhos na sessão atual:
> ```powershell
> $env:JAVA_HOME = 'C:\Users\eduar\AppData\Local\Programs\jdk-17\jdk-17.0.21.1+2'
> $env:ANDROID_HOME = 'C:\Users\eduar\AppData\Local\Android\Sdk'
> $adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
> ```

---

## 1. Iniciar o emulador

Abra um **PowerShell** (ou o terminal integrado do VS Code) e execute um dos comandos abaixo:

- **Celular padrão (`medium_phone`):**
  ```powershell
  & 'C:\Users\eduar\AppData\Local\Android\Sdk\emulator\emulator.exe' -avd medium_phone
  ```

- **Celular pequeno (`small_phone`):**
  ```powershell
  & 'C:\Users\eduar\AppData\Local\Android\Sdk\emulator\emulator.exe' -avd small_phone
  ```

- Mantenha esse terminal aberto enquanto estiver usando o emulador (ele abrirá a janela gráfica na tela).
- Para verificar se o emulador já está pronto e conectado ao `adb`:
  ```powershell
  & 'C:\Users\eduar\AppData\Local\Android\Sdk\platform-tools\adb.exe' devices
  ```
  Deve aparecer algo como `emulator-5554   device`.

---

## 2. Compilar o aplicativo (Debug)

No diretório `Android/`:

```powershell
cd c:\Git\dal\hanafuda\Android
$env:JAVA_HOME = 'C:\Users\eduar\AppData\Local\Programs\jdk-17\jdk-17.0.21.1+2'
$env:ANDROID_HOME = 'C:\Users\eduar\AppData\Local\Android\Sdk'
.\gradlew.bat assembleDebug
```

O APK será gerado em `Android\app\build\outputs\apk\debug\app-debug.apk`.

---

## 3. Instalar e abrir o aplicativo

### Opção A — via `adb` (rápido e direto)

```powershell
$adb = 'C:\Users\eduar\AppData\Local\Android\Sdk\platform-tools\adb.exe'
& $adb install -r 'c:\Git\dal\hanafuda\Android\app\build\outputs\apk\debug\app-debug.apk'
& $adb shell am start -n br.gpca.hanafuda.android/.MainActivity
```

### Opção B — via `android` CLI

```powershell
& 'C:\Users\eduar\AppData\AndroidCLI\android.exe' run `
  --apks='c:\Git\dal\hanafuda\Android\app\build\outputs\apk\debug\app-debug.apk' `
  --device=emulator-5554
```

### Fluxo rápido de desenvolvimento (recompilar + reinstalar + abrir)

```powershell
cd c:\Git\dal\hanafuda\Android
$env:JAVA_HOME = 'C:\Users\eduar\AppData\Local\Programs\jdk-17\jdk-17.0.21.1+2'
$env:ANDROID_HOME = 'C:\Users\eduar\AppData\Local\Android\Sdk'
$adb = "$env:ANDROID_HOME\platform-tools\adb.exe"

.\gradlew.bat assembleDebug
if ($LASTEXITCODE -eq 0) {
    & $adb install -r 'app\build\outputs\apk\debug\app-debug.apk'
    & $adb shell am start -n br.gpca.hanafuda.android/.MainActivity
}
```

---

## 4. Rodar em modo Debug (breakpoints e inspeção)

### 4.1 Iniciar o app aguardando o debugger

Use a flag `-D` do `am start` (ou `--debug` no `android run`). O app abrirá com a mensagem *"Waiting for Debugger"* até você anexar o depurador:

```powershell
$adb = 'C:\Users\eduar\AppData\Local\Android\Sdk\platform-tools\adb.exe'
& $adb shell am start -D -n br.gpca.hanafuda.android/.MainActivity
```

Ou via `android` CLI:

```powershell
& 'C:\Users\eduar\AppData\AndroidCLI\android.exe' run --debug `
  --apks='c:\Git\dal\hanafuda\Android\app\build\outputs\apk\debug\app-debug.apk' `
  --device=emulator-5554
```

### 4.2 Anexar o debugger do VS Code (JDWP)

1. Descubra o PID do app rodando no emulador e redirecione a porta JDWP para `localhost:8700`:
   ```powershell
   $adb = 'C:\Users\eduar\AppData\Local\Android\Sdk\platform-tools\adb.exe'
   $appPid = (& $adb shell pidof br.gpca.hanafuda.android).Trim()
   & $adb forward tcp:8700 "jdwp:$appPid"
   ```
2. Com a extensão **Extension Pack for Java** (ou **Debugger for Java**) instalada no VS Code, adicione esta configuração em `.vscode/launch.json`:
   ```json
   {
     "version": "0.2.0",
     "configurations": [
       {
         "type": "java",
         "name": "Attach to Hanafuda (Android)",
         "request": "attach",
         "hostName": "localhost",
         "port": 8700
       }
     ]
   }
   ```
3. Coloque seus breakpoints nos arquivos `.java` em `Android/app/src/main/java/` e pressione **F5** selecionando **Attach to Hanafuda (Android)**.

### 4.3 Acompanhar logs em tempo real (`logcat`)

Ver todos os logs filtrados pelo processo do Hanafuda:

```powershell
$adb = 'C:\Users\eduar\AppData\Local\Android\Sdk\platform-tools\adb.exe'
$appPid = (& $adb shell pidof br.gpca.hanafuda.android).Trim()
& $adb logcat --pid=$appPid
```

Ou filtrar apenas erros e exceções (crashes):

```powershell
$adb = 'C:\Users\eduar\AppData\Local\Android\Sdk\platform-tools\adb.exe'
& $adb logcat *:E
```

---

## 5. Comandos úteis

- **Fechar o emulador via terminal:**
  ```powershell
  & 'C:\Users\eduar\AppData\Local\Android\Sdk\platform-tools\adb.exe' -s emulator-5554 emu kill
  ```
- **Forçar parada do app:**
  ```powershell
  & 'C:\Users\eduar\AppData\Local\Android\Sdk\platform-tools\adb.exe' shell am force-stop br.gpca.hanafuda.android
  ```
- **Limpar dados/cache do app:**
  ```powershell
  & 'C:\Users\eduar\AppData\Local\Android\Sdk\platform-tools\adb.exe' shell pm clear br.gpca.hanafuda.android
  ```
- **Desinstalar o app:**
  ```powershell
  & 'C:\Users\eduar\AppData\Local\Android\Sdk\platform-tools\adb.exe' uninstall br.gpca.hanafuda.android
  ```
- **Listar AVDs disponíveis:**
  ```powershell
  & 'C:\Users\eduar\AppData\AndroidCLI\android.exe' emulator list
  ```
