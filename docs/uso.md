# 🎯 Uso

> Guía de uso de OpenClaw Android: cómo interactuar con la app, el gateway, la terminal y el frontend.

---

## 🏠 Dashboard

La pantalla principal muestra:

- **Estado del gateway**: indicador visual del estado actual
- **Acceso rápido** a terminal, logs y configuración
- **Información del sistema**: almacenamiento, versión de la app, uptime

---

## 📦 Instalación inicial

Al abrir la app por primera vez, el **wizard de setup** guía el proceso:

1. **Conexión a internet** necesaria para descargar Alpine Linux
2. **Instalación automática** del entorno base (Alpine + Node.js)
3. **Selección de plataformas** opcionales para instalar
4. **Estado listo** → acceso al gateway y terminal

> Si la instalación falla, revisa la [guía de troubleshooting](troubleshooting.md).

---

## 🌐 Gateway

El gateway es un servidor HTTP local que expone APIs para las plataformas.

### Iniciar / Detener

```kotlin
// Desde el bridge
startGateway()
stopGateway()
restartGateway()
```

### Verificar estado

```kotlin
getGatewayState()    // STARTING | READY | RESTARTING | FAILED
getGatewayUrl()      // http://127.0.0.1:18789
getGatewayUptime()   // "2h 15m"
```

### Health-check

```sh
# Desde terminal PRoot
curl http://127.0.0.1:18789/health
# → 200 OK si está operativo
```

> Consulta [Gateway](gateway.md) para más detalles.

---

## 🖥️ Terminal

La terminal nativa permite interactuar con Alpine Linux y OpenClaw mediante comandos.

### Sesiones

- **Máximo**: 4 sesiones simultáneas
- **Crear**: desde el botón `+` en la UI de terminal
- **Cambiar**: seleccionar sesión en la lista
- **Cerrar**: botón de cerrar en cada sesión

### Comandos básicos

```sh
# Verificar entorno
uname -m             # aarch64
apk --version        # 3.23.x
node --version       # 22.x
openclaw --version

# Navegar
pwd                  # /root
ls -la
cd /ruta

# Instalar paquetes
apk add nano htop
```

### Teclas especiales

| Tecla | Acción |
|:------|:-------|
| `ESC` | Cancelar / salir de modo |
| `TAB` | Autocompletar |
| `Ctrl+C` | Interrumpir comando |
| `↑/↓` | Historial de comandos |

> Consulta [Terminal](terminal.md) para más detalles.

---

## 🔧 Configuración

### Ajustes disponibles

| Pantalla | Descripción |
|:---------|:------------|
| **General** | Tema, idioma, información de la app |
| **Almacenamiento** | Espacio usado por Alpine y datos |
| **Plataformas** | Gestionar plataformas instaladas |
| **Canales** | Elegir entre estable / beta |
| **Herramientas** | Utilidades del sistema |
| **Avanzado** | Configuración experimental |
| **Keep-alive** | Mantener servicio en segundo plano |
| **Actualizaciones** | Buscar y aplicar actualizaciones |

### Idioma

La app soporta **español** e **inglés**. El idioma se detecta automáticamente del sistema y se puede cambiar en ajustes.

---

## 📡 Logs

El visor de logs (`OpenClawLogsActivity`) está disponible desde la **notificación del foreground service**.

- **Ver logs** en tiempo real
- **Copiar** logs al portapapeles
- **Limpiar** logs persistentes
- **Filtrado** por tipo de evento

---

## 📚 Documentos relacionados

- [🌐 Gateway](gateway.md)
- [🖥️ Terminal](terminal.md)
- [🎨 Frontend](frontend.md)
- [🔧 Troubleshooting](troubleshooting.md)
