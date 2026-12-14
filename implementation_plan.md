# Minimalist Wave Launcher — Plano de Arquitetura e Implementação

Aplicativo Android completo de substituição de tela inicial (*Home Screen Replacement*) inspirado no **Niagara Launcher**, com todas as funcionalidades da experiência base e da versão **Pro** desbloqueadas nativamente, projetado para rodar a **60/120fps** constantes com **Kotlin 2.x**, **Jetpack Compose (Material 3)** e **Clean Architecture**.

## 1. Stack Tecnológica e Arquitetura
- **Linguagem:** Kotlin 2.3+
- **UI:** Jetpack Compose + Material 3 (Dynamic Color / Material You) + Animações com `Animatable` e `Spring.DampingRatioLowBouncy`
- **Arquitetura:** MVVM + Clean Architecture (`data`, `domain`, `ui`)
- **Injeção de Dependência:** Hilt (Dagger + KSP)
- **Persistência:** Room Database + Jetpack DataStore Preferences
- **Assincronismo:** Coroutines + `StateFlow` / `SharedFlow`
- **SDK:** `minSdk = 26` (Android 8.0), `targetSdk = 35` (Android 15)
- **Rede (Clima):** Ktor Client + `kotlinx.serialization` + Open-Meteo API (Forecast + Geocoding, sem necessidade de API Key)

## 2. Fases de Execução Incremental
1. **Fase 1 (Fundação & Core):** Estrutura Gradle/Hilt/Room/DataStore, Manifesto de Home Launcher (`CATEGORY_HOME`, `singleTask`, `clearTaskOnLaunch`), catálogo assíncrono via `LauncherApps` com `LruCache` de ícones em `Dispatchers.IO`, Tela Inicial com Favoritos, Barra Alfabética com Efeito Onda + Haptics, gerenciamento de apps por pressão longa e Busca Universal (apps, atalhos, contatos, calculadora inline e web). Validação: `./gradlew assembleDebug`.
2. **Fase 2 (Pop-ups & Widgets):** Swipe para a direita abrindo cartão Pop-up flutuante (`ShortcutInfo` dinâmicos, Pastas Pop-up customizáveis e Pop-up Widget), integração completa de `AppWidgetHost` com Pilha de Widgets (`HorizontalPager`) no topo da home e Botão Flutuante estilo Niagara configurável (toque simples e swipe para cima). Validação: `./gradlew assembleDebug`.
3. **Fase 3 (Integrações do Sistema):** `NotificationListenerService` (notificações embutidas na lista, dispensar por gesto, resposta direta via `RemoteInput` e Resumo de Notificações agendado), Player de Mídia automático (`MediaSessionManager`), Agenda (`CalendarContract`) e Clima real (`Open-Meteo`) com modal completo de previsão horária/semanal e próximos compromissos. Validação: `./gradlew assembleDebug`.
4. **Fase 4 (Theming Pro & Polimento):** Suporte a Icon Packs externos (`appfilter.xml`), ícones vetoriais minimalistas embutidos por categoria (*Anycons*), modo texto puro, formatos adaptativos, fontes embutidas + importação de `.ttf`/`.otf`, 5 estilos de relógio, detecção de luminosidade do papel de parede (`WallpaperColors`), sugestões contextuais (fone Bluetooth e `UsageStatsManager`), Pausa de Uso (*Usage Breaker*), Backup e Restauração `.json` via SAF, tela de Configurações Pro completa e Onboarding guiado. Validação: `./gradlew assembleDebug`.
