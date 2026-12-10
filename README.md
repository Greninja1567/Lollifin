# Lollifin 🍬

Un cliente nativo de Jellyfin para **Android TV**, **Tablets** y **Teléfonos**, diseñado para combinar:
1. **La máxima compatibilidad de formatos de Wholphin**: Soporte universal de Direct Play para contenedores MKV, subtítulos estilizados ASS/SSA sin transcodificación en el servidor y audio sin pérdidas.
2. **La estabilidad y rendimiento de Moonfine**: Arquitectura limpia en Kotlin moderno con Jetpack Compose y Ktor.
3. **Motor dinámico de temas**: Personalización completa entre paletas (Wholphin Dark, Moonfine AMOLED Negro Puro, Material You dinámico, Sunset y Nord).
4. **Interfaz Wholphin**: Cabecera dinámica con póster/backdrop en alta resolución y navegación por carruseles horizontales con foco para control remoto y gestos táctiles.

---

## 📱 Soporte de Dispositivos

- **Android TV / Google TV**: Soporte nativo para control remoto D-pad, Leanback Launcher, efectos de escala y resplandor al enfocar tarjetas (*Focus Glow*).
- **Tablets**: Layouts adaptativos de gran escala con información detallada y navegación fluida.
- **Teléfonos**: Optimizado para uso a una mano con gestos táctiles y modo OSD intuitivo.

---

## 🎨 Motor de Temas

Lollifin incluye soporte integrado para:
- **Wholphin Clásico**: Slate Navy (`#0B1320`) con acento Jellyfin Cyan (`#00A4DC`).
- **Moonfine AMOLED**: Negro puro (`#000000`) para paneles OLED y máxima duración de batería, con acentos esmeralda y violeta.
- **Material You (Android 12+)**: Extracción dinámica de colores de tu fondo de pantalla.
- **Sunset Vibe**: Degradados nocturnos con acentos rosa neón.
- **Nord Frost**: Paleta nórdica fría de alto contraste.

---

## 🛠️ Tecnologías Utilizadas

- **Kotlin 2.0** con Jetpack Compose y Compose for TV.
- **AndroidX Media3 (ExoPlayer)** y puente de decodificación universal **libmpv** con respaldo inteligente por software.
- **Ktor Client & Kotlinx Serialization** para comunicación eficiente con la API REST de Jellyfin.
- **DataStore Preferences** para almacenamiento persistente y seguro de credenciales y personalización.
- **Coil 3** para carga de carátulas y fondos con caché en memoria y disco.

---

## 🚀 Compilación y Ejecución

Para compilar el proyecto en modo depuración (*Debug APK*):

```bash
./gradlew assembleDebug
```

El APK resultante se encontrará en:
`app/build/outputs/apk/debug/app-debug.apk`

