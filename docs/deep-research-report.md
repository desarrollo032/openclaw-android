# Alpine para OpenClaw Android con PRoot

## Resumen

La app usa `alpine-minirootfs` para `aarch64` como rootfs dentro de proot. Alpine documenta el minirootfs como la opción para contenedores y entornos chroot mínimos.

| Aspecto | Recomendación |
|---|---|
| Alpine versión | `3.23.4` (nuevas instalaciones) |
| Compatibilidad | `3.22.4` (cambio mínimo desde código actual) |
| Fallback | `3.21.7` |
| Node.js | `apk add nodejs npm` desde repos Alpine |
| pnpm | `npm install -g pnpm@latest-11` |

## Versiones Alpine

### Rama v3.23.x (primaria)

| Versión | Archivo |
|---|---|
| 3.23.4 | `alpine-minirootfs-3.23.4-aarch64.tar.gz` |
| 3.23.3 | `alpine-minirootfs-3.23.3-aarch64.tar.gz` |
| 3.23.2 | `alpine-minirootfs-3.23.2-aarch64.tar.gz` |
| 3.23.1 | `alpine-minirootfs-3.23.1-aarch64.tar.gz` |
| 3.23.0 | `alpine-minirootfs-3.23.0-aarch64.tar.gz` |

### Rama v3.22.x (compatibilidad)

| Versión | Archivo |
|---|---|
| 3.22.4 | `alpine-minirootfs-3.22.4-aarch64.tar.gz` |
| 3.22.3 | `alpine-minirootfs-3.22.3-aarch64.tar.gz` |
| 3.22.2 | `alpine-minirootfs-3.22.2-aarch64.tar.gz` |
| 3.22.1 | `alpine-minirootfs-3.22.1-aarch64.tar.gz` |
| 3.22.0 | `alpine-minirootfs-3.22.0-aarch64.tar.gz` |

## Repositorios APK

| Rama | main | community |
|---|---|---|
| v3.23 | `https://dl-cdn.alpinelinux.org/alpine/v3.23/main` | `https://dl-cdn.alpinelinux.org/alpine/v3.23/community` |
| v3.22 | `https://dl-cdn.alpinelinux.org/alpine/v3.22/main` | `https://dl-cdn.alpinelinux.org/alpine/v3.22/community` |

## Node.js

| Fuente | Ruta |
|---|---|
| Alpine apk (primaria) | `apk add nodejs npm` |
| Node.js oficial (ARM64 glibc) | `node-v22.22.2-linux-arm64.tar.xz` |
| Node.js MUSL oficial | No disponible en índices oficiales de nodejs.org |

**Conclusión:** Usar `apk add nodejs npm` como método principal. El fallback a `unofficial-builds.nodejs.org` es solo para compatibilidad heredada.

## Bloque de configuración

```sh
ALPINE_VERSION="3.23.4"
ALPINE_BRANCH="v${ALPINE_VERSION%.*}"
ALPINE_FILE="alpine-minirootfs-${ALPINE_VERSION}-aarch64.tar.gz"
ALPINE_URL="https://dl-cdn.alpinelinux.org/alpine/${ALPINE_BRANCH}/releases/aarch64/${ALPINE_FILE}"

# Repositorios
cat > /etc/apk/repositories <<EOF
https://dl-cdn.alpinelinux.org/alpine/${ALPINE_BRANCH}/main
https://dl-cdn.alpinelinux.org/alpine/${ALPINE_BRANCH}/community
EOF

# Paquetes base
apk add --no-cache bash ca-certificates curl libstdc++ libgcc tar xz

# Node.js + npm
apk add --no-cache nodejs npm

# pnpm
npm install -g pnpm@latest-11 --no-audit --no-fund
```

## Referencias

- Alpine official: [alpinelinux.org](https://alpinelinux.org)
- Node.js releases: [nodejs.org/download/release](https://nodejs.org/download/release)
