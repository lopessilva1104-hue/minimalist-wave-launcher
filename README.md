<div align="center">

<img src="./docs/assets/hero-banner.svg" alt="Minimalist Wave Launcher Pro Banner" width="100%" />

<br />

[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android SDK](https://img.shields.io/badge/Android-8.0%20--%2015%20(API%2026--35)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Performance](https://img.shields.io/badge/Frame%20Rate-60%20%2F%20120%20FPS-00B4D8?style=for-the-badge)](#animações-120fps--física-de-onda)
[![License: MIT](https://img.shields.io/badge/Licen%C3%A7a-MIT-F8FAFC?style=for-the-badge)](./LICENSE)

**Launcher Android minimalista de alta fluidez (60/120fps) inspirado no Niagara Launcher, construído do zero em Kotlin + Jetpack Compose com todas as funcionalidades Pro nativas e sem anúncios.**

[🌐 Ver Página Interativa (GitHub Pages)](./docs/index.html) · [📦 Baixar APK Release](../../releases/latest) · [🏗️ Arquitetura](#arquitetura--stack-tecnológica) · [🚀 Como Compilar](#como-compilar-e-instalar)

</div>

---

## ✨ Visão Geral

O **Minimalist Wave Launcher Pro** substitui a tela inicial do Android por uma experiência ergonômica projetada para **uso com uma só mão**, zero poluição visual e resposta tátil imediata:

- **Barra Alfabética em Onda (`★ A–Z #`)** com distorção gaussiana/cosseno calculada direto na fase de desenho (`Modifier.graphicsLayer`) para zero recomposições por pixel arrastado.
- **Motor de Temas com Preview ao Vivo** e **8 Presets de 1 clique** (*Material You*, *AMOLED Pure Black*, *Glassmorphism*, *Minimalista Claro*, *Nord*, *Dracula*, *Sepia/Warm* e *High Contrast*).
- **Pilha de Widgets Reais (`AppWidgetHost`) + 4 Widgets Minimalistas Integrados**, com seletor em acordeão, busca instantânea, preview real e redimensionamento de altura em tempo real.
- **Notificações Embutidas com Resposta Inline (`RemoteInput`)**, Resumo Agendado de Notificações, Player de Mídia Automático e Clima via **Open-Meteo** (sem necessidade de chave de API).

---

## 🌊 Animações 120fps & Física de Onda

| Recurso | Detalhes Técnicos |
| :--- | :--- |
| **Alphabet Wave Scrollbar Auto-Ocultável & Ergonômica** | Invisível em repouso na Home (`alpha = 0f`) com zona de toque sempre ativa na borda, proporção compacta na metade inferior (`☆ · # · A–Z · •`), ocultação de letras vazias e `FloatArray` zero-allocation a 120Hz. |
| **Ilha Modular Offline-First & Estética Cardless** | Relógio padrão *Split Baseline* (`08 15`) 100% preciso via broadcasts nativos (`ACTION_TIME_TICK`), ocultação estável da barra de status na Home, player de mídia transparente e marcadores independentes redimensionáveis (Relógio, Data, Clima, Bateria, Rede e Barras Vetoriais 5G/4G). |
| **Ajuste Ao Vivo da Área de Exibição & Ilha** | Editor interativo direto sobre a Home com moldura tracejada e 4 alças arrastáveis (Topo, Base, Esquerda, Direita), sincronização opcional da barra lateral e reposicionamento livre da Ilha com clamping dinâmico. |
| **Bolha Flutuante & Spring Back** | Indicador lateral acompanha o eixo `Y` com física de mola e retorna com `Spring.DampingRatioMediumBouncy` ao soltar. |
| **Feedback Tátil Preciso** | Vibração sutil (`HapticFeedbackType.TextHandleMove`) disparada exclusivamente na transição entre letras. |
| **Pop-up Folders & Swipe Right** | Arrastar qualquer favorito para a direita desloca o item progressivamente revelando o indicador antes de expandir o pop-up com `scaleIn` + `RenderEffect.createBlurEffect` (Android 12+). |
| **Clip Reveal Launch** | Abertura de aplicativos originada exatamente das coordenadas do item tocado via `ActivityOptions.makeClipRevealAnimation`. |
| **Controle de Velocidade** | Perfis de animação (*Rápida/Snappy*, *Normal*, *Relaxada*) com respeito automático ao `ANIMATOR_DURATION_SCALE` de acessibilidade do Android. |

---

## 🎨 Motor de Temas & Personalização Pro

- **Card de Pré-visualização em Tempo Real:** Fixado no topo da tela de Aparência para visualizar mudanças instantaneamente enquanto ajusta sliders e cores.
- **8 Presets Prontos (1 Clique):**
  - `Material You Dinâmico` (extração automática via `WallpaperColors`)
  - `AMOLED Pure Black` (`#000000` puro para máxima economia em telas OLED)
  - `Glassmorphism / Fosco` (cards translúcidos com borda de `1dp` e desfoque)
  - `Minimalista Claro`, `Nord`, `Dracula`, `Sepia / Warm` e `High Contrast`
- **Tipografia, Ícones & Layout:**
  - **7 Estilos de Relógio:** *Minimalista Clean*, *Clássico*, *Negrito/Editorial*, *Empilhado (Horas/Minutos)*, *Híbrido*, *Ponto / Dot Matrix* e *Analógico Minimalista (`Canvas`)* com slider de escala.
  - **Formatos & Estilo de Ícone:** Círculo, Squircle, Quadrado Arredondado, Gota (*Teardrop*), **Ícones Monocromáticos** (`ColorMatrix` com tint da cor de destaque), suporte a **Icon Packs externos** (`appfilter.xml`), **Anycons vetoriais** por categoria e modo **Texto Puro** ou **Somente Ícones**.
  - **Fontes Customizadas:** Famílias embutidas + importação de arquivos `.ttf` / `.otf` via armazenamento interno.
  - **Ergonomia Total:** Alinhamento à Esquerda, Centralizado ou à Direita (modo canhoto), barra alfabética configurável (Direita, Esquerda, Ambas ou Oculta), densidade vertical e posição vertical dos favoritos.

---

## 🧩 Sistema Completo de Widgets

### 1. Seletor Customizado em Acordeão
- Lista todos os providers instalados via `AppWidgetManager.getInstalledProviders()` **agrupados por aplicativo**, com contador de widgets e busca instantânea por nome ou descrição.
- Exibe a **pré-visualização real** (`loadPreviewImage`) e dimensões calculadas em células (`W × H`).
- Suporte completo ao fluxo oficial do Android: solicitação de permissão `ACTION_APPWIDGET_BIND`, lançamento automático da Activity de configuração (`startAppWidgetConfigureActivityForResult`) e limpeza de `appWidgetId` órfãos em caso de cancelamento.

### 2. Quatro Widgets Minimalistas Integrados
1. **Clima + Agenda Completa:** Condição climática atual (Open-Meteo) + próximos compromissos do `CalendarContract`.
2. **Status do Dispositivo:** Gráfico circular de bateria, uso de RAM, armazenamento livre, status de áudio Bluetooth e atalho rápido de lanterna (`CameraManager`).
3. **Notas Rápidas / Checklist:** Lista interativa persistida localmente no Room Database diretamente na tela inicial.
4. **Atalhos Rápidos:** Acesso de 1 toque para Busca Universal, Configurações do Launcher e atualização de clima/agenda.

### 3. Gerenciador da Pilha de Widgets (Widget Stack)
- Navegação horizontal fluida (`HorizontalPager` com efeito sutil de parallax/escala e auto-rotação opcional).
- Redimensionamento de altura em tempo real com notificação responsiva ao widget (`updateAppWidgetOptions`), ajuste de arredondamento, padding, estilo de container (*Transparente*, *Glass* ou *Card Sólido*), reordenação e reconfiguração (`WIDGET_FEATURE_RECONFIGURABLE`).

---

## ⚡ Produtividade, Bem-Estar & Integrações Nativas

- **Busca Universal Inteligente + Calculadora Inline:** Normalização de acentos (`musica` → `Música`), tolerância a erros de digitação (*fuzzy matching*), siglas/abreviações (`wpp`/`wa` → `WhatsApp`, `yt` → `YouTube`), últimos 3 apps buscados, abertura via tecla `Enter` e fechamento automático do teclado ao rolar (`WindowInsets.ime`).
- **Gestos Globais, Perfil de Trabalho & Biometria:** Duplo toque em área vazia para bloquear a tela preservando biometria (`GLOBAL_ACTION_LOCK_SCREEN`), suporte completo a *Work Profile / Dual Apps* com selo corporativo e proteção de Apps Ocultos via `BiometricPrompt`.
- **Performance 120Hz & Clima Offline-First:** Pré-carregamento assíncrono de pacotes e ícones favoritos na `Application`, *Baseline Profiles* (`androidx.profileinstaller`), sincronização periódica de clima via `WorkManager` com leitura instantânea em cache e build Release otimizada com R8 (`isMinifyEnabled` + `isShrinkResources`).
- **Notificações Interativas & Resumo Agendado:** Visualize prévias discretas abaixo de cada app na Home, deslize para dispensar, responda mensagens diretamente (*Inline Reply*) ou agrupe apps barulhentos em entregas programadas (ex.: `12:00` e `19:00`).
- **Player de Mídia Automático:** Card elegante controlado via `MediaSessionManager` que surge no topo apenas quando há áudio ativo.
- **Sugestões Contextuais & Pausa de Uso:** Sugere apps de música/podcast ao detectar fones Bluetooth e exibe lembrete consciente opcional (*Usage Breaker*) em apps marcados como distração.
- **Backup & Restauração JSON:** Exporte e restaure favoritos, pastas pop-up, apps ocultos, nomes customizados e todas as preferências via *Storage Access Framework (SAF)*.

---

## 🏗️ Arquitetura & Stack Tecnológica

O projeto segue **MVVM + Clean Architecture** com separação estrita em camadas `ui`, `domain` e `data`, injeção de dependência com **Hilt** e estado reativo unidirecional com `StateFlow`.

```mermaid
flowchart TD
    subgraph UI["Camada UI (Jetpack Compose + Material 3)"]
        HS["HomeScreen & AlphabetWaveBar"]
        SS["SearchSheet & InlineCalculator"]
        PF["PopupFolderCard & WidgetStack"]
        ST["SettingsScreen (Live Preview) & Onboarding"]
        VM["HomeViewModel / SettingsViewModel"]
    end

    subgraph DOMAIN["Camada Domain (Modelos & Regras)"]
        MD["AppItem · LauncherPreferences · ThemePresets"]
        UC["WavePhysicsCalculator · CalculatorEngine"]
    end

    subgraph DATA["Camada Data & Serviços Android"]
        AR["AppRepository (LauncherApps + LruCache IO)"]
        DB["Room v2 (Favoritos, Pastas, Notas, Resumo)"]
        DS["Jetpack DataStore (Preferências & Temas)"]
        WH["AppWidgetHostManager & DeviceStatusManager"]
        NL["WaveNotificationListener & MediaSession"]
        WT["WeatherRepository (Ktor + Open-Meteo) & Calendar"]
    end

    HS --> VM
    SS --> VM
    PF --> VM
    ST --> VM
    VM --> DOMAIN
    VM --> AR
    VM --> DB
    VM --> DS
    VM --> WH
    VM --> NL
    VM --> WT
```

### Estrutura de Pacotes (`app/src/main/java/com/minimalist/wavelauncher`)

```text
com.minimalist.wavelauncher
├── data
│   ├── backup/         # Exportação e importação JSON completa via SAF
│   ├── calendar/       # Leitura de próximos compromissos (CalendarContract)
│   ├── local/          # Room Database v2 (DAOs, Entities, MIGRATION_1_2) & DataStore
│   ├── media/          # Monitoramento reativo de MediaSessionManager
│   ├── notification/   # NotificationListenerService, Inline Reply e Resumo Agendado
│   ├── repository/     # AppRepository (LauncherAppsCallback, LruCache, IconPackParser)
│   ├── system/         # DeviceStatusManager (Bateria, RAM, Storage, Bluetooth, Lanterna)
│   ├── weather/        # Cliente Ktor + Open-Meteo API (sem API key)
│   └── widget/         # AppWidgetHostManager (previews, células, bind e reconfiguração)
├── di/                 # Módulos Dagger Hilt (AppModule)
├── domain
│   ├── model/          # Modelos imutáveis, ThemePresets e configurações visuais
│   └── util/           # Motor matemático da calculadora inline e utilitários
└── ui
    ├── components/     # AlphabetWaveScrollbar, ClockHeader, BuiltInWidgets, Pickers
    ├── home/           # HomeScreen, HomeViewModel, PopupFolders, FloatingWaveButton
    ├── onboarding/     # Fluxo guiado e opcional de permissões
    ├── search/         # Busca Universal instantânea
    ├── settings/       # Tela de Configurações com SettingsLivePreviewCard
    └── theme/          # Motor Material 3, fontes customizadas e AnimationMotion
```

---

## 🚀 Como Compilar e Instalar

### Pré-requisitos
- **JDK 21** (ex.: Eclipse Temurin 21)
- **Android SDK 35 / 36** (`minSdk = 26`, `targetSdk = 35`)

### Comandos Gradle

```bash
# Executar testes unitários
./gradlew testDebugUnitTest

# Gerar APK de desenvolvimento (Debug)
./gradlew assembleDebug

# Gerar APK otimizado de produção (Release)
./gradlew assembleRelease
```

### Dica de Instalação no Android 13, 14 e 15 (Configurações Restritas)
Ao instalar o `.apk` manualmente (*sideload*), o Android bloqueia inicialmente o acesso às notificações por segurança. Para ativar as **Notificações Embutidas** e o **Player de Mídia**:
1. Abra **Configurações do Android → Aplicativos → Minimalist Wave Launcher**.
2. Toque no menu **`⋮`** (canto superior direito) e selecione **Permitir configurações restritas**.
3. Ative o acesso às notificações nas configurações do launcher e defina-o como **App de Tela Inicial padrão**.

---

## 📄 Licença

Distribuído sob a licença **MIT**. Consulte o arquivo [LICENSE](./LICENSE) para mais informações.
