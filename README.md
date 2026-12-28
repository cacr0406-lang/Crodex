# Crodex

**Crodex** es la experiencia completa de **OpenAI Codex** (CLI y Desktop) adaptada nativamente para **Android**, **Tablets** y **Chromebook**, compilada automáticamente con **GitHub Actions**.

## Versiones (Product Flavors)

| Versión | Flavor | Descripción |
| :--- | :--- | :--- |
| **Teléfonos** | `phone` | Interfaz móvil compacta con navegación inferior (`Agente`, `Workspace`, `Terminal`) y cajón lateral de proyectos e hilos. |
| **Tablets** | `tablet` | Interfaz de escritorio de 3 paneles estilo PC: barra lateral de proyectos/hilos, chat/agente central con diffs inline e inspector de archivos/terminal. |
| **Chromebook** | `chromebook` | Basada en la versión de Tablet, compilada con soporte ChromeOS (`android.hardware.type.pc`), ventanas redimensionables, arquitecturas `x86_64` + `arm64-v8a` y atajos de teclado (`Ctrl+Enter`, `Ctrl+N`, `Ctrl+B`, `Ctrl+J`). |

## Características principales

- **Logo y estética Codex**: Ícono adaptativo inspirado en OpenAI Codex y tema oscuro de alto contraste.
- **Autenticación dual**:
  - **Cuenta OpenAI / ChatGPT**: Inicio de sesión integrado mediante WebView OAuth o token de sesión.
  - **OpenAI API Key**: Conexión directa con tu clave `sk-...` y URL base personalizable.
- **Modo Local y Modo Nube**:
  - **Local**: Agente autónomo con herramientas reales (`list_directory`, `read_file`, `write_file`, `search_code`, `run_command`), visor de diffs inline y terminal integrada sobre el almacenamiento local.
  - **Nube**: Ejecución remota en la nube de OpenAI / Codex Cloud.
- **Políticas de aprobación**: `Suggest`, `Auto-Edit` y `Full-Auto`.

## Compilación con GitHub Actions

Cada push a `main` ejecuta el workflow [build-android.yml](.github/workflows/build-android.yml), generando los 3 APKs como artefactos descargables:
- `Crodex-Phone.apk`
- `Crodex-Tablet.apk`
- `Crodex-Chromebook.apk`

### Compilación local

```bash
./gradlew assemblePhoneRelease assembleTabletRelease assembleChromebookRelease
```
