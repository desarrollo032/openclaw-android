# Alpine exacto para tu app Android con PRoot y OpenClaw

## Resumen ejecutivo

> Estado de implementación: el código de la app ya fue alineado con la recomendación principal (`ALPINE_VERSION = "3.23.4"`, repos APK `v3.23`, Node.js/npm desde `apk` y `pnpm@latest-11` vía npm).

Para tu arquitectura y tu patrón de ejecución, la elección correcta de Alpine no es una ISO, sino **`minirootfs` para `aarch64`**. La documentación oficial de Alpine describe explícitamente **“mini root filesystem”** como la opción pensada para **contenedores** y **entornos chroot mínimos**, y además indica que para ARM de 64 bits la arquitectura correcta es **`aarch64`**. Tu propio proyecto también está orientado a **ARM64 / `arm64-v8a`**, guarda el rootfs en `filesDir/alpine-rootfs`, y hoy fija `ALPINE_VERSION = "3.22.0"` en el descargador. citeturn15view0turn1view0 fileciteturn0file4 fileciteturn0file8 fileciteturn0file5

Mi recomendación operativa es esta: **usa `alpine-minirootfs-3.23.4-aarch64.tar.gz` para instalaciones nuevas**; conserva **`3.22.4`** como línea de compatibilidad si quieres minimizar cambios respecto al código actual; deja **`3.21.7`** sólo como plan B de compatibilidad. Alpine marca **3.23** como la rama estable actual y la página oficial de descargas muestra **3.23.4** como la versión Alpine actual; además, la tabla oficial de ramas muestra que **3.23** y **3.22** siguen disponibles con sus ramas estables y sus `minirootfs` aarch64 publicados. citeturn1view0turn16view0turn5view0turn0view0turn10view0

En **Node.js** hay una conclusión importante: en los índices oficiales de `nodejs.org` que inspeccioné para **v22.22.2**, **latest-v22.x** y **latest-v24.x** sí aparecen artefactos **`linux-arm64.tar.xz`**, pero **no** aparece un artefacto oficial **`linux-arm64-musl.tar.xz`**. Tu script actual ya refleja esa realidad: primero intenta **`apk add nodejs npm`** dentro de Alpine, y sólo después cae a un **fallback no oficial** de `unofficial-builds.nodejs.org` para `linux-arm64-musl`. Por eso, si quieres priorizar **fuentes oficiales Alpine/Node**, la ruta más sólida para esta app es **Node desde `apk` en la rama Alpine fijada**, no un tarball MUSL oficial de `nodejs.org`, porque ese tarball oficial no aparece en los listados consultados. citeturn20view0turn22view0turn21view0turn12view0 fileciteturn0file15

## Contexto técnico de tu app

Tu app no está montando Alpine como sistema arrancable, sino como **rootfs aislado** bajo PRoot. El `README` declara ABI `arm64-v8a`; `OpenClawProot` documenta el layout `filesDir/alpine-rootfs`; `AlpineDownloader` descarga el `minirootfs` oficial de Alpine desde `dl-cdn.alpinelinux.org`; y los grupos de instalación separan **entorno base** de **frameworks Node/pnpm**. Eso encaja exactamente con el caso de uso que Alpine documenta para **mini root filesystem**: contenedores y chroots mínimos, no imágenes ISO de instalación. fileciteturn0file4 fileciteturn0file8 fileciteturn0file5 fileciteturn0file20 citeturn15view0

También conviene fijar que tu base actual está algo desalineada con lo que hoy está disponible oficialmente: el código sigue anclado a **Alpine 3.22.0** y **Node 22.22.2**, mientras que Alpine publica ya `3.22.4` y `3.23.4`, y Node publica `22.22.3` como último `latest-v22.x`. Si quieres el **menor cambio posible**, actualizar `3.22.0 → 3.22.4` es el movimiento conservador; si quieres el **mejor punto de partida para instalaciones nuevas**, `3.23.4` es la opción más limpia. Eso es una inferencia razonable a partir de la versión fijada en tu código y de las ramas/revisiones estables disponibles hoy. fileciteturn0file5 fileciteturn0file15 citeturn16view0turn0view0turn5view0turn22view0

## Versiones Alpine exactas

### Matriz de compatibilidad

La siguiente matriz resume qué línea usar según tu objetivo de despliegue. Está basada en la tabla oficial de ramas de Alpine y en los índices oficiales `releases/aarch64` de cada rama. citeturn16view0turn5view0turn0view0turn10view0

| Rama | Último `minirootfs` aarch64 visto | Ventajas | Inconvenientes | Recomendación |
|---|---|---|---|---|
| `3.23.x` | `alpine-minirootfs-3.23.4-aarch64.tar.gz` | Rama estable actual; mejor punto de partida para instalaciones nuevas; `main` y `community` publicados para la rama; Alpine 3.23 aparece como rama estable actual | Cambia de rama respecto a tu `3.22.0` actual | **Primaria** |
| `3.22.x` | `alpine-minirootfs-3.22.4-aarch64.tar.gz` | Cambio mínimo desde tu código actual; misma rama base que ya usas; todos los point releases `3.22.0`–`3.22.4` están publicados | No es la rama estable actual; menos limpia para nuevas instalaciones si también pinchas `community` | **Compatibilidad** |
| `3.21.x` | `alpine-minirootfs-3.21.7-aarch64.tar.gz` | Último escalón de retrocompatibilidad si algo de 3.22/3.23 te rompe | Rama más antigua; no es el default correcto para nuevas instalaciones | **Sólo fallback** |

El punto que más pesa aquí es que Alpine recomienda usar una **rama estable fija** y no `edge` cuando necesitas algo repetible; además, el wiki oficial advierte expresamente que **no uses `edge` en producción** ni cuando necesites instalaciones deterministas y repetibles. citeturn18view0turn16view0

```mermaid
timeline
    title Ruta recomendada de upgrade Alpine para OpenClaw Android
    2025-05-30 : Sale la rama v3.22
    2025-12-03 : Sale la rama v3.23
    2026-04-15 : Se publican 3.22.4 y 3.23.4
    2026-05 : Nuevas instalaciones -> 3.23.4
    2026-05 : Compatibilidad / rollback -> 3.22.4
```

### Serie v3.23.x

El índice oficial de `v3.23/releases/aarch64/` muestra exactamente estos `minirootfs` para `aarch64`, junto con sus ficheros auxiliares `.sha256` y, cuando existe, `.asc`. En **3.23.1**, el índice oficial no lista `.asc`, así que lo marco como **`no especificado`**. citeturn5view0

| Versión | Archivo exacto | URL tar.gz | URL `.sha256` | URL `.asc` |
|---|---|---|---|---|
| `3.23.4` | `alpine-minirootfs-3.23.4-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.4-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.4-aarch64.tar.gz.sha256` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.4-aarch64.tar.gz.asc` |
| `3.23.3` | `alpine-minirootfs-3.23.3-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.3-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.3-aarch64.tar.gz.sha256` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.3-aarch64.tar.gz.asc` |
| `3.23.2` | `alpine-minirootfs-3.23.2-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.2-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.2-aarch64.tar.gz.sha256` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.2-aarch64.tar.gz.asc` |
| `3.23.1` | `alpine-minirootfs-3.23.1-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.1-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.1-aarch64.tar.gz.sha256` | `no especificado` |
| `3.23.0` | `alpine-minirootfs-3.23.0-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.0-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.0-aarch64.tar.gz.sha256` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/alpine-minirootfs-3.23.0-aarch64.tar.gz.asc` |

### Serie v3.22.x

El índice oficial de `v3.22/releases/aarch64/` muestra estos `minirootfs` aarch64 para toda la serie `3.22.x`, con `.sha256` y `.asc` en todos los point releases listados. citeturn0view0

| Versión | Archivo exacto | URL tar.gz | URL `.sha256` | URL `.asc` |
|---|---|---|---|---|
| `3.22.4` | `alpine-minirootfs-3.22.4-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.4-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.4-aarch64.tar.gz.sha256` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.4-aarch64.tar.gz.asc` |
| `3.22.3` | `alpine-minirootfs-3.22.3-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.3-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.3-aarch64.tar.gz.sha256` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.3-aarch64.tar.gz.asc` |
| `3.22.2` | `alpine-minirootfs-3.22.2-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.2-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.2-aarch64.tar.gz.sha256` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.2-aarch64.tar.gz.asc` |
| `3.22.1` | `alpine-minirootfs-3.22.1-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.1-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.1-aarch64.tar.gz.sha256` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.1-aarch64.tar.gz.asc` |
| `3.22.0` | `alpine-minirootfs-3.22.0-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.0-aarch64.tar.gz` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.0-aarch64.tar.gz.sha256` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/releases/aarch64/alpine-minirootfs-3.22.0-aarch64.tar.gz.asc` |

## Repositorios y paquetes que conviene fijar

Para que la instalación siga siendo reproducible, conviene fijar en config **las rutas de rama estable explícitas**, no `edge`. Alpine documenta que los repositorios se definen en `/etc/apk/repositories`, que una rama estable tiene sus propios `main` y `community`, y que para mayor seguridad es preferible **`https`**. El mismo wiki oficial avisa además de que mezclar estable y `edge` puede romper el sistema. citeturn18view0turn16view0

Estas son las bases que conviene pinchar en tu app:

| Rama | `main` | `community` |
|---|---|---|
| `v3.23` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/main` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/community` |
| `v3.22` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/main` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/community` |
| `v3.21` | `https://dl-cdn.alpinelinux.org/alpine/v3.21/main` | `https://dl-cdn.alpinelinux.org/alpine/v3.21/community` |

Tu script base ya deja muy claro cuál es su conjunto mínimo de runtime dentro del rootfs: **`bash ca-certificates libstdc++ libgcc curl tar xz`**. Y el script de frameworks instala **`nodejs npm`** vía `apk` como primera opción, antes de intentar cualquier fallback manual. Ésa es precisamente la lista que yo mantendría como base canónica para la documentación/configuración. fileciteturn0file13 fileciteturn0file15

Si quieres verificar firmas `.asc` además del SHA256, la documentación oficial de Alpine recomienda descargar la firma, importar la clave del firmante y verificarla con `gpg --verify`; si no quieres introducir GnuPG en tu flujo móvil, al menos mantén la verificación por `.sha256`, que Alpine documenta como comprobación recomendada de integridad. citeturn15view0

## Node.js y pnpm en Alpine musl

### Qué existe oficialmente

En el ecosistema oficial actual aparecen dos caminos muy distintos. Por un lado, **Alpine `apk`** ya empaqueta Node.js en `main` para `aarch64`: en **v3.22/main/aarch64** el paquete `nodejs` es **`22.22.2-r0`**, y en **v3.23/main/aarch64** es **`24.14.1-r0`**. Además, Alpine empaqueta `pnpm` en `community`: **`10.9.0-r0`** para `v3.22/community/aarch64` y **`10.24.0-r0`** para `v3.23/community/aarch64`. Eso te da una ruta completamente **oficial Alpine** y **musl-nativa**. citeturn26view1turn26view0turn26view3turn26view2

Por otro lado, en **`nodejs.org`** sí están publicados los tarballs oficiales **ARM64** de las líneas LTS, pero como **`linux-arm64.tar.xz`**, no como **`linux-arm64-musl.tar.xz`**. Concretamente, el directorio oficial de **v22.22.2** lista `node-v22.22.2-linux-arm64.tar.xz` y sus ficheros `SHASUMS256.txt`/`.asc`; `latest-v22.x` lista `node-v22.22.3-linux-arm64.tar.xz`; y `latest-v24.x` lista `node-v24.15.0-linux-arm64.tar.xz`. En las tres vistas oficiales consultadas no aparece `linux-arm64-musl`. citeturn20view0turn22view0turn21view0turn12view0

Ésa es la razón técnica de fondo por la que tu script actual hace lo que hace: **método 1**, `apk add nodejs npm`; **método 2**, fallback a `unofficial-builds.nodejs.org` para `node-v22.22.2-linux-arm64-musl`. Si tu criterio es “**priorizar Alpine y Node oficiales**”, yo dejaría **`apk add nodejs npm`** como ruta primaria y trataría el fallback MUSL no oficial sólo como compatibilidad heredada. fileciteturn0file15

### Qué hacer en esta app

Mi recomendación para **producción** es esta:

- **Nuevas instalaciones**: `Alpine 3.23.4` + repos fijos `v3.23/main` y `v3.23/community` + `apk add nodejs npm` + `pnpm` instalado por `npm` o `corepack`. Esto te coloca sobre la rama estable actual de Alpine y sobre un Node musl-nativo empaquetado por Alpine. citeturn1view0turn16view0turn26view0
- **Máxima compatibilidad con tu código actual**: `Alpine 3.22.4` + `nodejs 22.22.2-r0` desde `apk`, porque tu código ya fija `NODE_VERSION = "22.22.2"` y tu descargador sigue en la rama 3.22. fileciteturn0file5 fileciteturn0file15 citeturn26view1turn0view0
- **No usar `edge`** ni mezclar estable con `edge/testing` en esta app. Alpine lo desaconseja expresamente para entornos de producción y para instalaciones repetibles. citeturn18view0

Para **pnpm**, la documentación oficial dice que si no usas el modo standalone o `@pnpm/exe`, necesitas **Node.js al menos v22**; además, muestra como métodos soportados `npm install -g pnpm@latest-11` y la vía `corepack`, previa actualización de Corepack. La propia tabla de compatibilidad de pnpm marca que **Node 22** y **Node 24** son compatibles con **pnpm 11**. Por eso, para parecerte a tu instalador actual sin introducir demasiados cambios, la opción más directa es **`npm install -g pnpm@latest-11 --no-audit --no-fund`**; si más adelante quieres mayor reproducibilidad, sustituyes `latest-11` por una versión exacta ya validada internamente. citeturn13view2turn13view1turn13view0 fileciteturn0file15

Si quieres una ruta todavía más “repo-pinned”, Alpine también publica `pnpm` como paquete en `community`; pero ahí cambias de la estrategia actual de tu app y, además, en `v3.22` te quedas en `pnpm 10.9.0-r0`, mientras que en `v3.23` vas a `10.24.0-r0`. Yo lo trataría como una alternativa posible, no como el cambio inicial recomendado, porque tu flujo actual ya asume `npm` para instalar pnpm y no has indicado que OpenClaw esté probado con esos `pnpm` del repo. citeturn26view3turn26view2

La siguiente tabla resume los artefactos Node relevantes para tu decisión. En la fila MUSL oficial marco **`no especificado`** porque ese artefacto no aparece en los índices oficiales consultados de `nodejs.org`. citeturn20view0turn22view0turn21view0

| Objetivo | Archivo | URL oficial | SHA256 | Fichero de sumas / firma |
|---|---|---|---|---|
| **Compatibilidad con tu script actual** | `node-v22.22.2-linux-arm64.tar.xz` | `https://nodejs.org/download/release/v22.22.2/node-v22.22.2-linux-arm64.tar.xz` | `465162c9e1821b2168b2740351ae8f191b24b58313f0cf9873a7ccd200a66e12` | `https://nodejs.org/download/release/v22.22.2/SHASUMS256.txt` y `https://nodejs.org/download/release/v22.22.2/SHASUMS256.txt.asc` |
| **Último LTS de la línea 22** | `node-v22.22.3-linux-arm64.tar.xz` | `https://nodejs.org/download/release/v22.22.3/node-v22.22.3-linux-arm64.tar.xz` | `1c4a9933a5e45bc88f54f70b5f91232c127ec49f1a5989d23fb85824c7adf9b7` | `https://nodejs.org/download/release/latest-v22.x/SHASUMS256.txt` y `https://nodejs.org/download/release/latest-v22.x/SHASUMS256.txt.asc` |
| **LTS actual de la línea 24** | `node-v24.15.0-linux-arm64.tar.xz` | `https://nodejs.org/download/release/v24.15.0/node-v24.15.0-linux-arm64.tar.xz` | `f3d5a797b5d210ce8e2cb265544c8e482eaedcb8aa409a8b46da7e8595d0dda0` | `https://nodejs.org/download/release/latest-v24.x/SHASUMS256.txt` y `https://nodejs.org/download/release/latest-v24.x/SHASUMS256.txt.asc` |
| **MUSL oficial solicitado** | `node-vXX-linux-arm64-musl.tar.xz` | `no especificado` | `no especificado` | `no especificado` |

## Bloque listo para copiar

El bloque siguiente está pensado para **documentación/config** y sigue la ruta que considero más sólida para tu app hoy: **Alpine 3.23.4**, repositorios fijados a `v3.23`, paquetes base exactos de tu script, **Node y npm desde Alpine** y **pnpm vía npm** para no depender de un tarball MUSL no oficial. También deja comentada la línea de compatibilidad que más se parece a tu código actual. citeturn5view0turn18view0turn26view0turn13view0 fileciteturn0file13 fileciteturn0file15

```text
# OpenClaw Android + PRoot + Alpine aarch64
# Recomendación principal para instalaciones nuevas:
ALPINE_VERSION="${ALPINE_VERSION:-3.23.4}"

# Compatibilidad mínima con tu código actual:
# ALPINE_VERSION="${ALPINE_VERSION:-3.22.4}"

ALPINE_BRANCH="v${ALPINE_VERSION%.*}"
ALPINE_FILE="alpine-minirootfs-${ALPINE_VERSION}-aarch64.tar.gz"
ALPINE_URL="https://dl-cdn.alpinelinux.org/alpine/${ALPINE_BRANCH}/releases/aarch64/${ALPINE_FILE}"
ALPINE_SHA256_URL="${ALPINE_URL}.sha256"

case "$ALPINE_VERSION" in
  3.23.1) ALPINE_ASC_URL="no especificado" ;;
  *)      ALPINE_ASC_URL="${ALPINE_URL}.asc" ;;
esac

# Sustituye <tu.paquete> por el packageName real de tu app.
APP_FILES_DIR="${APP_FILES_DIR:-/data/data/<tu.paquete>/files}"
OPENCLAW_ROOTFS="${APP_FILES_DIR}/alpine-rootfs"
STAGE_DIR="${STAGE_DIR:-/tmp/openclaw-alpine}"
PROOT_BIN="${PROOT_BIN:-/ruta/a/libproot.so}"

mkdir -p "$STAGE_DIR" "$OPENCLAW_ROOTFS"
cd "$STAGE_DIR"

# Descargar rootfs oficial de Alpine
curl -fL "$ALPINE_URL" -o "$ALPINE_FILE"

# Verificar integridad por SHA256
curl -fL "$ALPINE_SHA256_URL" -o "${ALPINE_FILE}.sha256"
sha256sum -c "${ALPINE_FILE}.sha256"

# Verificación opcional por firma si el .asc existe
if [ "$ALPINE_ASC_URL" != "no especificado" ]; then
  curl -fL "$ALPINE_ASC_URL" -o "${ALPINE_FILE}.asc"
  # Requiere la clave pública del firmante de Alpine ya importada:
  # gpg --verify "${ALPINE_FILE}.asc" "${ALPINE_FILE}"
fi

# Extraer en la ruta que usa OpenClaw
rm -rf "$OPENCLAW_ROOTFS"
mkdir -p "$OPENCLAW_ROOTFS"
tar -xzf "$ALPINE_FILE" -C "$OPENCLAW_ROOTFS"

# Fijar repositorios APK estables y reproducibles
cat > "$OPENCLAW_ROOTFS/etc/apk/repositories" <<EOF
https://dl-cdn.alpinelinux.org/alpine/${ALPINE_BRANCH}/main
https://dl-cdn.alpinelinux.org/alpine/${ALPINE_BRANCH}/community
EOF

# Ejecutar dentro de Alpine vía PRoot:
"$PROOT_BIN" -0 -r "$OPENCLAW_ROOTFS" -w /root /bin/sh -lc '
set -e
apk update
apk add --no-cache bash ca-certificates curl libstdc++ libgcc tar xz
apk add --no-cache nodejs npm
npm install -g pnpm@latest-11 --no-audit --no-fund
node --version
npm --version
pnpm --version
'

# Referencias oficiales de Node.js ya validadas para documentación:
NODE_COMPAT_VERSION="22.22.2"
NODE_COMPAT_FILE="node-v${NODE_COMPAT_VERSION}-linux-arm64.tar.xz"
NODE_COMPAT_URL="https://nodejs.org/download/release/v${NODE_COMPAT_VERSION}/${NODE_COMPAT_FILE}"
NODE_COMPAT_SHASUMS_URL="https://nodejs.org/download/release/v${NODE_COMPAT_VERSION}/SHASUMS256.txt"
NODE_COMPAT_SHASUMS_ASC_URL="https://nodejs.org/download/release/v${NODE_COMPAT_VERSION}/SHASUMS256.txt.asc"

NODE_LTS22_VERSION="22.22.3"
NODE_LTS22_FILE="node-v${NODE_LTS22_VERSION}-linux-arm64.tar.xz"
NODE_LTS22_URL="https://nodejs.org/download/release/v${NODE_LTS22_VERSION}/${NODE_LTS22_FILE}"
NODE_LTS22_SHASUMS_URL="https://nodejs.org/download/release/latest-v22.x/SHASUMS256.txt"
NODE_LTS22_SHASUMS_ASC_URL="https://nodejs.org/download/release/latest-v22.x/SHASUMS256.txt.asc"

NODE_LTS24_VERSION="24.15.0"
NODE_LTS24_FILE="node-v${NODE_LTS24_VERSION}-linux-arm64.tar.xz"
NODE_LTS24_URL="https://nodejs.org/download/release/v${NODE_LTS24_VERSION}/${NODE_LTS24_FILE}"
NODE_LTS24_SHASUMS_URL="https://nodejs.org/download/release/latest-v24.x/SHASUMS256.txt"
NODE_LTS24_SHASUMS_ASC_URL="https://nodejs.org/download/release/latest-v24.x/SHASUMS256.txt.asc"

# Tarball MUSL oficial de Node.js para arm64 en nodejs.org:
NODE_MUSL_FILE="no especificado"
NODE_MUSL_URL="no especificado"

# Si quieres inspeccionar el tarball oficial ARM64 de Node.js (glibc, no recomendado
# como runtime Alpine musl sin validación adicional), puedes descargarlo así:
# curl -fL "$NODE_COMPAT_URL" -o "$NODE_COMPAT_FILE"
# curl -fL "$NODE_COMPAT_SHASUMS_URL" -o SHASUMS256.txt
# grep " $NODE_COMPAT_FILE$" SHASUMS256.txt | sha256sum -c -

# Fallback NO oficial que hoy ya usa tu script, sólo documentado por compatibilidad:
# https://unofficial-builds.nodejs.org/download/release/v22.22.2/node-v22.22.2-linux-arm64-musl.tar.xz
```

## Conclusión operativa

Si quieres una decisión clara y profesional para esta app, yo la dejaría así: **`alpine-minirootfs-3.23.4-aarch64.tar.gz`**, repositorios fijados a **`/alpine/v3.23/main`** y **`/alpine/v3.23/community`**, paquetes base **`bash ca-certificates curl libstdc++ libgcc tar xz`**, **Node y npm desde Alpine `apk`**, y **pnpm vía `npm install -g pnpm@latest-11`** mientras no definas internamente un pin exacto de pnpm. Eso respeta tu arquitectura `aarch64`, encaja con PRoot/chroot, evita `edge`, evita ISOs, y evita depender como camino principal de un tarball MUSL no oficial de Node que no aparece en los índices oficiales de `nodejs.org` consultados. citeturn15view0turn18view0turn26view0turn13view2turn13view0turn20view0turn22view0turn21view0 fileciteturn0file4 fileciteturn0file8 fileciteturn0file15

Si, por el contrario, tu prioridad absoluta es **mover lo mínimo posible respecto al código existente**, la combinación más razonable es **`3.22.4`** como minirootfs y **`nodejs 22.22.2-r0`** desde `apk`, manteniendo la lógica actual de OpenClaw casi intacta pero cerrando el gap entre `3.22.0` y el último point release disponible de esa rama. fileciteturn0file5 fileciteturn0file15 citeturn0view0turn26view1
