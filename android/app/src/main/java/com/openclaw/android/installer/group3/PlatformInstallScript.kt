package com.openclaw.android.installer.group3

/**
 * PlatformInstallScript — Script del Grupo 3: Plataformas opcionales.
 *
 * Fases: openclaw, verify
 *
 * Instala OpenClaw con pnpm dentro del entorno Alpine (que ya tiene Node.js
 * y pnpm gracias al Grupo 2). También ejecuta verificación final.
 *
 * Se ejecuta DENTRO del rootfs Alpine vía proot, DESPUÉS del Grupo 2.
 */
object PlatformInstallScript {

    fun generate(
        openclawChannel: String = "estable"
    ): String {
        val ocPackage = if (openclawChannel == "beta") "openclaw@beta" else "openclaw"
        val channelLabel = if (openclawChannel == "beta") "beta" else "estable"

        return """
            set +e

            ocPackage="$ocPackage"
            channelLabel="$channelLabel"
            MARKER_DIR=/root/.openclaw-install
            LOG_FILE=/root/.openclaw/install.log

            cd "@@MARKER_DIR" 2>/dev/null || true
            export PWD="@@MARKER_DIR"

            phase_start() { echo "PHASE:@@1:start:@@2"; }
            phase_step()  { echo "PHASE:@@1:step:@@2"; }
            phase_ok()    { touch "@@MARKER_DIR/@@1.done"; echo "PHASE:@@1:ok:@@2"; }
            phase_skip()  { echo "PHASE:@@1:skip:@@2"; }
            phase_err()   { echo "PHASE:@@1:error:@@2"; echo "FALLO:@@1 @@2"; }
            phase_done()  { [ -f "@@MARKER_DIR/@@1.done" ]; }

            run_log() {
                tmp="/root/tmp/openclaw-run-@@@@.log"
                "@@@" > "@@tmp" 2>&1
                code="@@?"
                cat "@@tmp" 2>/dev/null || true
                cat "@@tmp" >> "@@LOG_FILE" 2>/dev/null || true
                rm -f "@@tmp"
                return "@@code"
            }

            . /etc/profile.d/openclaw-node.sh 2>/dev/null || true
            . /etc/profile.d/openclaw-pnpm.sh 2>/dev/null || true

            write_openclaw_wrapper() {
                if [ -f /usr/local/lib/node_modules/openclaw/openclaw.mjs ]; then
                    mkdir -p /usr/local/bin
                    rm -f /usr/local/bin/openclaw
                    cat > /usr/local/bin/openclaw << 'OCWRAP'
            #!/bin/sh
            export PWD="@@{PWD:-@@MARKER_DIR}"
            export OPENCLAW_HOME="@@{OPENCLAW_HOME:-/data/home/.openclaw}"
            export TMPDIR="@@{TMPDIR:-/root/tmp}"
            if [ -f /root/.openclaw/proot-cwd-fix.cjs ]; then
                case " @@{NODE_OPTIONS:-} " in
                    *" --require /root/.openclaw/proot-cwd-fix.cjs "*) ;;
                    *) export NODE_OPTIONS="@@{NODE_OPTIONS:-} --require /root/.openclaw/proot-cwd-fix.cjs" ;;
                esac
            fi
            exec /usr/local/bin/node /usr/local/lib/node_modules/openclaw/openclaw.mjs "@@@"
            OCWRAP
                    chmod +x /usr/local/bin/openclaw
                fi
            }

            # ── PHASE 10: OpenClaw installation ────────────────────────────────
            if [ -f /usr/local/lib/node_modules/openclaw/openclaw.mjs ]; then
                write_openclaw_wrapper
                phase_skip openclaw "OpenClaw ya instalado"
            else
                phase_start openclaw "Instalando OpenClaw (@@channelLabel) con pnpm"
                cd "@@MARKER_DIR"
                export PWD="@@MARKER_DIR"
                run_log /usr/local/bin/pnpm install -g @@ocPackage --config.fund=false --config.audit=false
                code="@@?"
                if [ "@@code" -ne 0 ]; then
                    phase_step openclaw "pnpm fallo; limpiando store y reintentando"
                    /usr/local/bin/pnpm store prune >/dev/null 2>&1 || true
                    run_log /usr/local/bin/pnpm install -g @@ocPackage --config.fund=false --config.audit=false --prefer-offline
                    code="@@?"
                fi
                if [ "@@code" -ne 0 ]; then
                    phase_err openclaw "No se pudo instalar OpenClaw con pnpm"
                    exit 1
                fi
                write_openclaw_wrapper
                /usr/local/bin/openclaw --version >/dev/null 2>&1 || { phase_err openclaw "openclaw --version fallo tras pnpm"; exit 1; }
                phase_ok openclaw "OpenClaw @@channelLabel instalado con pnpm"
            fi

            # ── PHASE 12: Final verification ───────────────────────────────────
            phase_start verify "Verificacion final"
            /usr/local/bin/npm cache clean --force >/dev/null 2>&1 || true
            rm -rf /root/tmp/node-v*.tar.xz /root/tmp/SHASUMS256-* /root/tmp/npm-cache /tmp/npm-* /var/cache/apk/* /etc/apk/cache/* 2>/dev/null || true
            mkdir -p /root/tmp /root/.openclaw/tmp
            chmod 1777 /root/tmp /tmp /var/tmp 2>/dev/null || true
            apk cache clean >/dev/null 2>&1 || true
            if ! /usr/local/bin/openclaw --version 2>&1; then
                phase_err verify "openclaw --version fallo"
                exit 1
            fi
            phase_ok verify "OpenClaw operativo"

            echo "GROUP3_DONE"
        """.trimIndent().replace("@@", "$")
    }
}
