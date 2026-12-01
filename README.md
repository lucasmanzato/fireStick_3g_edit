<div align="center">

# 🔥 fireStick_3g_edit

**Fire TV Stick (3ª geração) mais leve: sem anúncios, sem telemetria, sem trailer tocando sozinho, e com um cartão "Tocando agora" na home.**

![Fire OS 7.7](https://img.shields.io/badge/Fire%20OS-7.7.1.8-FF9900?logo=amazon&logoColor=white)
![Android 9](https://img.shields.io/badge/Android-9-3DDC84?logo=android&logoColor=white)
![RAM 1 GB](https://img.shields.io/badge/RAM-1%20GB-orange)
![Sem root](https://img.shields.io/badge/root-n%C3%A3o%20precisa-success)
![Reversível](https://img.shields.io/badge/revers%C3%ADvel-1%20comando-blue)

</div>

Irmão do [MiTV-AESP0-edit](https://github.com/lucasmanzato/MiTV-AESP0-edit), agora pro **Fire TV Stick 3ª geração** (`AFTSSS`).
O stick tem só **1 GB de RAM**, e a Amazon enche ele de anúncios, rastreamento, telemetria e trailers que tocam sozinhos na home.

Tudo é feito pelo PC, via **ADB na rede**, **sem root**. **Nada é desinstalado**: o estado original fica salvo em `backup\` e volta com `.\restore.ps1`.

> O Fire OS é bem mais fechado que o Android TV do Mi Stick. Tem uma seção inteira sobre [o que não deu](#-o-que-não-deu) e por quê.

---

## ✨ O que muda

| | |
|---|---|
| 🎵 **Tocando agora** | Quando tem música tocando (Spotify, YouTube Music, ...) e você está na home, aparece um cartão no canto superior direito com **capa, música, artista e progresso**. Ele não pega o foco: o controle continua navegando na home normalmente, e ⏯ ⏭ controlam a música. Some quando a música para ou quando você abre outro app. |
| 🧹 **Debloat** | Anúncios (ofertas, ID de anúncio, ShopTV), **ACR** (reconhece o que passa na tela pra vender anúncio), telemetria, **trailers automáticos**, recomendações, áudio multi-ambiente, setup de Echo/Matter, Amazon Kids, Amazon Fotos/Música, protetor de tela da Amazon, tutoriais. |
| ⚡ **Animações em 0,5x** | Tudo parece mais rápido. |
| 💤 **Sem segundo plano** | Prime Video, Netflix, YouTube, Globoplay, Max, Crunchyroll, UniTV, Twitch, Kick e IPTVs não ficam rodando quando fechados (Spotify liberado, pro Spotify Connect e pro cartão). |

**Não mexe em:** Alexa / pesquisa por voz, Prime Video, Appstore, espelhamento, controle, teclado, atualização do sistema e nenhum app seu.

## 📊 Antes × depois

Medido 6 minutos depois de ligar, nas duas vezes:

| | Antes | Depois |
|---|:---:|:---:|
| **RAM disponível** | 🟠 ~226 MB | 🟢 ~279 MB |
| **Swap livre** | 🟠 ~125 MB | 🟢 ~154 MB |
| **Pacotes da Amazon desativados** | 0 | 32 |

O ganho é menor que no Mi Stick: sem root, a home da Amazon (~100 MB) e o Prime Video, que ela usa no banner do topo, continuam. Veja abaixo.

---

## 🚧 O que não deu

### 🏠 Home própria (como a do Mi Stick)

Era o plano principal e **não deu sem root**:

- A home da Amazon (`com.amazon.tv.launcher`) é **protegida**: `pm disable-user` responde `Cannot disable a protected package`.
- O Fire OS **ignora** `cmd package set-home-activity`. O comando responde "Success", mas a tecla Home continua indo pra Amazon.
- O Fire OS tem um jeito próprio de desviar a tecla Home (`CustomHomeButtonHandler`, ação `com.amazon.tv.action.CUSTOM_HOME`). Mas ele só vale pro app que **já está na tela**, e exige uma permissão (`com.amazon.permission.RECEIVE_CUSTOM_HOME`) que só apps da Amazon têm.
- A alternativa testada foi um serviço de acessibilidade que abre a home própria quando a da Amazon aparece. **Funciona, mas com ~5 s de atraso**: depois de um Home, o Android segura qualquer abertura de app por 5 s (proteção do sistema, que só apps com permissão de sistema furam). Fica a home da Amazon na tela e, 5 s depois, troca. Ruim de usar, e a home da Amazon continua ocupando RAM igual.

Por isso ficou a home da Amazon, enxuta, com o cartão **desenhado por cima**. Um overlay não abre app nenhum, então não sofre o atraso.

### 🎨 Mudar a home da Amazon

Não dá pra alterar layout, header, cores, nada: é um app de sistema assinado pela Amazon. O que dá é tirar o que ela carrega (trailers, recomendações, anúncios) e **desenhar por cima** dela, que é o que o cartão faz.

### 📦 Pacotes protegidos

A Amazon não deixa desativar estes (eles estão comentados no `debloat.txt`):

| Pacote | O que é |
|---|---|
| `com.amazon.ftvads.deeplinking` | links dos anúncios da home |
| `com.amazon.device.crashmanager` | relatórios de crash |
| `com.amazon.device.logmanager` | coleta de logs |

`pm hide`, `pm suspend` e `pm uninstall --user 0` também são bloqueados pelo Fire OS, então `disable-user` é o único jeito sem root.

### 🎬 Prime Video em segundo plano

`com.amazon.firebat` gasta ~100–150 MB, mas **ele é o Prime Video**. O `com.amazon.avod` que aparece instalado é só um atalho vazio. Desativar o firebat quebra o Prime, então ele só fica impedido de rodar em segundo plano. A home ainda acorda ele pro banner do topo.

### 🔁 "O Fire OS desfaz tudo no reboot" (não desfaz, mas parecia)

No primeiro teste, depois de reiniciar, **tudo tinha voltado**. Não é a Amazon desfazendo: o `adb reboot` do Fire OS reinicia **sem gravar** as configurações pendentes (estado dos pacotes e o `appops.xml`). O `apply.ps1` e o `restore.ps1` forçam a gravação (`cmd appops write-settings`) e esperam 30 s antes de reiniciar.

> Mexeu em algo na mão via ADB? Espere uns 30 s antes de reiniciar o stick.

---

## 🚀 Tutorial

### 1. Preparar o Fire Stick

1. **Configurações → Minha Fire TV → Sobre** → clique 7× no nome do dispositivo (libera as Opções do desenvolvedor).
2. **Minha Fire TV → Opções do desenvolvedor** → ative **Depuração ADB**.
3. Anote o IP: **Minha Fire TV → Sobre → Rede**.

### 2. Preparar o PC (Windows)

```powershell
winget install Google.PlatformTools      # adb
winget install Microsoft.OpenJDK.17      # Java para compilar o app do cartão
```

Android SDK (só linha de comando, sem Android Studio):

```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
New-Item -ItemType Directory -Force "$sdk\cmdline-tools" | Out-Null
Invoke-WebRequest https://dl.google.com/android/repository/commandlinetools-win-13114758_latest.zip -OutFile $env:TEMP\clt.zip
Expand-Archive $env:TEMP\clt.zip "$sdk\cmdline-tools\tmp"; Move-Item "$sdk\cmdline-tools\tmp\cmdline-tools" "$sdk\cmdline-tools\latest"
$env:JAVA_HOME = (Get-ChildItem "C:\Program Files\Microsoft" -Directory -Filter "jdk-17*")[0].FullName
cmd /c "echo y| `"$sdk\cmdline-tools\latest\bin\sdkmanager.bat`" --sdk_root=`"$sdk`" `"platforms;android-34`" `"build-tools;34.0.0`""
```

### 3. Rodar

```powershell
.\backup.ps1  -Tv 192.168.100.111:5555   # só lê: salva o estado ORIGINAL em backup\
.\overlay\build.ps1                      # gera overlay\out\nowplaying.apk (sem Gradle)
.\apply.ps1   -Tv 192.168.100.111:5555   # aplica tudo e reinicia o stick
```

Na primeira conexão aparece **"Permitir depuração?"** na TV → marque *sempre permitir* → OK.

> O `backup.ps1` **se recusa a sobrescrever** um backup existente. Se rodasse depois do apply, salvaria o estado modificado como "original". Use `-Force` só depois de um reset ou de um restore.

### ↩️ Voltar ao original

```powershell
.\restore.ps1 -Tv 192.168.100.111:5555
```

Reativa os pacotes, volta animações e acessibilidade aos valores do `backup\`, libera o segundo plano, desinstala o `app.nowplaying` e reinicia.

---

## 🛠️ Personalizar

| O quê | Onde |
|---|---|
| Pacotes desativados | `debloat.txt` (comente com `#` pra manter) |
| Apps bloqueados em segundo plano | `common.ps1` → `$noBackground` |
| Posição do cartão | `Overlay.java` → `lp.gravity`, `lp.x`, `lp.y` |
| Cores / tamanho do cartão | `Overlay.java` → `TEXT`, `DIM`, `ACCENT`, `build()` |

Depois de mexer no cartão: `.\overlay\build.ps1` e `adb install -r overlay\out\nowplaying.apk`.

## 🔒 Como o cartão funciona (e o que ele vê)

O `app.nowplaying` não tem tela nem ícone. São dois serviços:

- **`Listener`**: um *notification listener*, porque é o que o Android exige pra ler as sessões de mídia de outros apps (título, artista, capa, posição). **Não lê as notificações.**
- **`Overlay`**: um serviço de acessibilidade que recebe **só** o evento "mudou o app em primeiro plano" (`typeWindowStateChanged`, com `canRetrieveWindowContent="false"`, então não lê nada do conteúdo da tela). Quando é a home da Amazon e algo está tocando, ele desenha o cartão numa janela de overlay que não recebe foco nem toque.

Gasta ~20 MB de RAM. Sem internet, sem permissões extras.

## 📁 Estrutura

```
apply.ps1 / restore.ps1 / backup.ps1   scripts ADB
common.ps1                             caminho do adb, conexão, listas compartilhadas
debloat.txt                            pacotes desativados (um por linha)
backup/                                estado original do stick (gerado, fora do git)
overlay/
  build.ps1                            aapt2 → javac → d8 → zipalign → apksigner
  AndroidManifest.xml
  res/xml/overlay.xml                  config do serviço de acessibilidade
  src/app/nowplaying/
    Listener.java                      lê o que está tocando
    Overlay.java                       detecta a home da Amazon e desenha o cartão
```

Sem Gradle, sem bibliotecas: só o SDK do Android.

---

## ❓ Dúvidas

**Atualização do Fire OS desfaz?** Pode reativar alguma coisa. Rode `.\apply.ps1` de novo. Depois de um reset de fábrica, ative a depuração, rode `.\backup.ps1 -Force` e depois o apply.

**O cartão não aparece.** Confira se a música está *tocando* (pausada ele some) e se você está na tela inicial. Se o stick foi resetado ou atualizado, rode o `apply.ps1` de novo: ele religa os dois serviços.

**O IP mudou.** Veja em *Minha Fire TV → Sobre → Rede* e passe com `-Tv <ip>:5555`.
