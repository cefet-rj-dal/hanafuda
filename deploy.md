# Guia de Deploy e Publicação — Hanafuda Android

Este documento descreve o procedimento padrão para gerar uma nova versão assinada (`.aab`) do aplicativo **Hanafuda** (`br.gpca.hanafuda.android`) e publicá-la no **Google Play Console**.

---

## 1. Pré-requisitos e Toolchain

O projeto segue o stack unificado com o Sim Evolution:

- **JDK 17:** `C:\Users\eduar\AppData\Local\Programs\jdk-17\jdk-17.0.21.1+2`
- **Gradle Wrapper:** `8.11.1` (`android/gradle/wrapper/gradle-wrapper.properties`)
- **Android Gradle Plugin (AGP):** `8.9.1` (`android/build.gradle`)
- **Android SDK:** `compileSdk 36`, `targetSdk 36` (Android 16), `minSdk 24` (Android 7.0)
- **Assinatura:** **Assinatura de apps do Google Play** (*Play App Signing*) ativada. A keystore local atua como **chave de upload** e é mantida exclusivamente no repositório privado de credenciais (fora deste repositório público).

> **Segurança:** nunca coloque arquivos `.jks`, `HanafudaKey`, `senha.txt`, `output.zip` ou senhas em texto puro neste repositório público.

---

## 2. Checklist antes de gerar o `.aab`

1. **Testar em modo debug no emulador / celular físico** (veja [debug.md](debug.md)), verificando especialmente:
   - Layout *edge-to-edge* (barras de status, recorte de câmera e barra de navegação no Android 15/16).
   - Partida completa até a tela de vencedor (`ShowWinner`).
2. **Incrementar a versão** em `android/app/build.gradle`:
   - `versionCode`: número inteiro estritamente maior que a versão anterior enviada ao Play Console (ex.: `300` → `301`).
   - `versionName`: versão legível para o usuário (ex.: `'3.0.0'` → `'3.0.1'`).

```gradle
defaultConfig {
    applicationId "br.gpca.hanafuda.android"
    minSdk 24
    targetSdk 36
    versionCode 301
    versionName '3.0.1'
}
```

---

## 3. Gerar o Android App Bundle (`.aab`) assinado

No PowerShell, a partir da pasta `android/`, informe o caminho da chave de upload (no repositório privado) e as credenciais via propriedades `-P`:

```powershell
cd c:\Git\dal\hanafuda\android
$env:JAVA_HOME = 'C:\Users\eduar\AppData\Local\Programs\jdk-17\jdk-17.0.21.1+2'
$env:ANDROID_HOME = 'C:\Users\eduar\AppData\Local\Android\Sdk'

.\gradlew.bat clean bundleRelease `
  -PKEYSTORE_FILE=C:\Git\eogasawara\develop\android\hanafuda\HanafudaKey `
  -PKEYSTORE_PASSWORD=<SENHA_DA_KEYSTORE> `
  -PKEY_ALIAS=gpcacefetrj `
  -PKEY_PASSWORD=<SENHA_DA_CHAVE>
```

O pacote assinado será gerado em:

```text
android\app\build\outputs\bundle\release\app-release.aab
```

### Validação rápida do pacote gerado

Opcionalmente, confirme a assinatura e os metadados antes do upload:

```powershell
# Verificar assinatura do AAB
jarsigner -verify android\app\build\outputs\bundle\release\app-release.aab

# Conferir versionCode, versionName e targetSdkVersion no manifesto mesclado
Select-String -Path android\app\build\intermediates\merged_manifests\release\processReleaseManifest\AndroidManifest.xml -Pattern "versionCode|versionName|targetSdkVersion|minSdkVersion"
```

---

## 4. Publicação no Google Play Console

1. Acesse o **Google Play Console** e abra o aplicativo **Hanafuda** (`br.gpca.hanafuda.android`).
2. No menu lateral, vá em **Testar e lançar** → **Produção** → **Criar nova versão**.
3. Em **Pacotes de apps**, faça o upload de:
   `android\app\build\outputs\bundle\release\app-release.aab`
4. Verifique na tabela exibida pelo Play Console:
   - **Tipo:** `App bundle`
   - **SDK de destino:** `36`
   - **Níveis de API:** `24 ou superior`
   - **Versão:** correspondente ao `versionCode (versionName)` configurado no Gradle.
5. Preencha as **Notas da versão** nos idiomas ativos (`en-US` e `pt-BR`):
   ```xml
   <en-US>
   • Summary of changes in English.
   </en-US>
   <pt-BR>
   • Resumo das alterações em português (Brasil).
   </pt-BR>
   ```
6. Clique em **Avançar**, revise eventuais avisos *(o aviso sobre ausência de arquivo de desofuscação R8/ProGuard é esperado enquanto `minifyEnabled false`)* e clique em **Salvar**.
7. Vá em **Visão geral da publicação** e clique em **Enviar mudanças para revisão**.

### Publicação gerenciada (*Managed Publishing*)

- Se a **Publicação gerenciada** estiver **ativada**, após a aprovação do Google o app ficará em **Visão geral da publicação → Alterações prontas para publicação** aguardando o clique final em **Publicar mudanças** para entrar no ar na Play Store.
- Se estiver **desativada**, a nova versão entra no ar automaticamente logo após a aprovação.

---

## 5. Notas sobre `gradle-wrapper.jar`

O arquivo `.gitignore` da raiz ignora `*.jar`. Caso faça um clone limpo e `./gradlew.bat` acuse `ClassNotFoundException: org.gradle.wrapper.GradleWrapperMain`, garanta que `android/gradle/wrapper/gradle-wrapper.jar` esteja presente (ou adicione `!android/gradle/wrapper/gradle-wrapper.jar` no `.gitignore` se desejar versioná-lo).

---

## 6. Deploy do Backend `amews` (Tomcat 10 — Ubuntu 24)

O serviço web auxiliar (`tomcat/amews`, Jakarta EE 6.0 / Java 11) já tem o pacote limpo (sem credenciais) em `tomcat/deploy/amews.war`.

### Subir no servidor Ubuntu 24 com Tomcat 10
1. Copie `tomcat/deploy/amews.war` para `/var/lib/tomcat10/webapps/amews.war`.
2. Após o Tomcat descompactar em `/var/lib/tomcat10/webapps/amews/`, copie o `amews.properties` do repositório privado para:
   - `/var/lib/tomcat10/webapps/amews/WEB-INF/classes/amews.properties`, **ou**
   - um caminho externo (ex.: `/etc/amews/amews.properties`) definindo a variável de ambiente `AMEWS_PROPERTIES=/etc/amews/amews.properties` (ou `-Damews.properties=/etc/amews/amews.properties`) no serviço do Tomcat 10.
3. Reinicie o serviço se alterou o arquivo de propriedades:
   ```bash
   sudo systemctl restart tomcat10
   ```
