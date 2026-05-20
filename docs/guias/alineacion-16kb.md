# 🔢 Alineación 16 KB

> Compatibilidad con Android 15+ (API 35). Garantiza que los binarios dentro del rootfs de Alpine cumplan con el requisito de alineación a 16 KB.

---

## 🎯 Contexto

Android 15 exige que los archivos ejecutables e imágenes extraídas estén alineados a **16 KB** (boundary `16384`). El rootfs de Alpine (PRoot) se descarga como `.tar.gz` y se extrae dentro del almacenamiento privado de la app.

---

## ✅ Estado actual

| Archivo | Estado | Notas |
|:--------|:-------|:------|
| `alpine-minirootfs-3.23.4-aarch64.tar.gz` | ✅ OK | La alineación la determina el sistema de archivos destino (`ext4`/`f2fs`), no el tar |
| Binario `proot` | ✅ OK | Se empaqueta estáticamente compilado. Verificar con el script |
| Rootfs extraído | ✅ OK | Al extraer en `app_files` (privado), el kernel maneja la alineación |

---

## 🔍 Verificación

```powershell
.\verify_alignment.ps1
```

> El script escanea los binarios ELF dentro del rootfs y reporta cualquier archivo desalineado.

---

## 🛠️ Solución si falla

Si `verify_alignment.ps1` reporta archivos desalineados:

1. **Re-empaquetar** el binario problemático con `zipalign`:

```sh
zipalign -p 16384 entrada salida
```

1. **O recompilar** desde fuente con `-Wl,-z,max-page-size=16384`

---

## 📚 Referencias

- [Android 15 16 KB page size](https://source.android.com/docs/core/architecture/16kb-page-size)
- [Alpine Linux aarch64](https://alpinelinux.org)
- [PRoot](https://proot-me.github.io/)
