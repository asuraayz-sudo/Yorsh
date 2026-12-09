# Yorsh

Uploader de músicas local e player, feito em **Kotlin + Compose Multiplatform** para **Android** e **Windows**.

A ideia: você faz música e quer passar as faixas do PC para o Android (ou do Android para o PC) sem depender de nuvem. O Yorsh organiza tudo em **pastas → discos → faixas**, reproduz com um player completo e sincroniza pela rede local com um **código de 6 dígitos**.

## O que tem

- **Perfil** com nome e foto (1:1), login com Google (Android) ou **modo offline**.
- **Biblioteca em pastas**: você precisa de pelo menos uma pasta. Cada pasta aceita capa 1:1 ou ícone de pasta.
- **Discos** com capa 1:1, nome e tipo: `EP`, `SINGLE`, `ALBUM` ou `WORK`.
  - `WORK` permite subir a mesma faixa mais de uma vez (takes numerados).
- **Renomear, excluir, trocar capa, adicionar** em todos os níveis.
- **Upload de áudio** local, com título/artista/duração lidos das tags.
- **Player full-screen** com capa desfocada, zoom lento, seek, shuffle, repeat, fila e mini player.
- **Sincronização LAN**:
  - Um dispositivo inicia o servidor (opcionalmente ao abrir o app) e mostra o código.
  - O outro digita o código e conecta (ou informa o IP manualmente).
  - Opção de **conectar automaticamente** ao último servidor.
  - Faixas novas são transferidas nos dois sentidos; atualização periódica enquanto conectado.
- **Atualização pelo GitHub**: verifica releases, baixa o APK e instala **por cima**, sem desinstalar.
- Tema **escuro monocromático** no estilo do RichX (preto absoluto, cartões de vidro, tipografia Inter, reveals, transições com fade+scale).

## Login com Google

O botão usa **Credential Manager** no Android. Para funcionar, informe em **Ajustes → Conta Google** o **Web Client ID** de um projeto no Google Cloud:

1. Google Cloud Console → APIs & Services → Credentials.
2. Crie um **OAuth client ID** do tipo *Web application*.
3. Copie o Client ID (`xxxxx.apps.googleusercontent.com`) e cole em Ajustes.

Também crie um **OAuth client ID do tipo Android** com o package `app.yorsh` e o SHA-1 da assinatura:

```
5B:9B:8A:F6:9B:66:9F:E8:92:96:63:0B:7F:AE:D6:DA:C4:77:E5:79
```

Sem Client ID, use o **modo offline** — a biblioteca, o player e a sincronização funcionam normalmente. No Windows, use o modo offline (o Credential Manager é Android).

## Sincronizar

1. Android: **Sincronizar → Iniciar servidor**. Aparece um código de 6 dígitos.
2. Windows: **Sincronizar → digite o código → Conectar**. (Ou o contrário.)
3. As faixas adicionadas de qualquer lado vão para o outro em até 20 segundos. Use **Sincronizar agora** para forçar.
4. Exclusões também são propagadas (tombstones), então uma faixa apagada não volta na próxima sincronização.

Requisitos: mesma rede Wi-Fi/LAN, portas `47821–47832` (HTTP) e `47824/UDP` (descoberta). Se a rede bloquear broadcast, use o campo **IP manual**.

## Build

O build roda no GitHub Actions:

- Android: `gradle :composeApp:assembleRelease` → APK assinado.
- Windows: `gradle :composeApp:createDistributable` → pasta com `Yorsh.exe`; `packageMsi` gera o instalador quando o WiX está disponível.

Assinatura Android: o keystore fica no secret `KEYSTORE_BASE64` do repositório. **O mesmo keystore é obrigatório** para que as atualizações instalem por cima. Não troque a chave entre versões.

## Estrutura

```
composeApp/
  src/commonMain/    modelos + expectativas de plataforma
  src/jvmMain/       telas Compose, biblioteca, servidor/cliente LAN, player, updater
  src/androidMain/   Media3, Credential Manager, FileProvider, pickers
  src/desktopMain/   player javax.sound, FileDialog, entrada do Windows
```

## Versão

`0.0.1` — primeiro release.
