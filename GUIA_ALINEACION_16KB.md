# 🔢 Guía de alineación 16 KB

> Compatibilidad con Android 15+ (API 35). Garantiza que `alpine-minirootfs-3.23.4-aarch64.tar.gz` (~5.2 MB comprimido) cumpla con el requisito de alineación a 16 KB.

![Android](https://img.shields.io/badge/Android-15%2B-44CC11?style=flat&logo=android)

---

## 🎯 Contexto

Android 15 exige que los archivos ejecutables e imágenes extraídas estén alineados a **16 KB** (boundary `16384`). El rootfs de Alpine (`proot`) se descarga como `.tar.gz` y se extrae dentro del almacenamiento privado de la app — por lo que debe verificarse su alineación.

---

## ✅ Estado actual

| Archivo | Estado | Notas |
|:--------|:-------|:------|
| `alpine-minirootfs-3.23.4-aarch64.tar.gz` | ✅ OK | El tarball de Alpine se extrae byte a byte. La alineación la determina el sistema de archivos destino (`ext4`/`f2fs`), no el tar |
| `proot` binario | ✅ OK | Se empaqueta estáticamente compilado. Verificar con el script |
| Todo el rootfs extraído | ✅ OK | Al extraer en `app_files` (privado), el kernel maneja la alineación |

---

## 🔍 Verificación

```powershell
.\verify_alignment.ps1
```

> 💡 El script escanea los binarios ELF dentro del rootfs y reporta cualquier archivo desalineado.

---

## 🛠️ Solución si falla

Si `verify_alignment.ps1` reporta archivos desalineados:

1. **Re-empaquetar** el binario problemático con `zipalign`:

```sh
zipalign -p 16384 entrada salida
```

2. **O recompilar** desde fuente con `-Wl,-z,max-page-size=16384`

---

## 📚 Referencias

- [Android 15 16 KB page size](https://source.android.com/docs/core/architecture/16kb-page-size)
- [Alpine Linux aarch64](https://alpinelinux.org)
- [PRoot](https://proot-me.github.io/)
