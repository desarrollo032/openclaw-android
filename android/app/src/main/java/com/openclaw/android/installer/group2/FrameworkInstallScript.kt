package com.openclaw.android.installer.group2

/**
 * FrameworkInstallScript — Script del Grupo 2: Frameworks y librerías.
 *
 * Fases: nodejs, npm, pnpm
 *
 * Instala Node.js y npm desde los repos Alpine (apk add nodejs npm),
 * instala pnpm via npm y verifica las versiones.
 * Asume que el Grupo 1 (BaseInstallScript) ya ejecutó write_cwd_fix
 * y write_node_env (/etc/profile.d/openclaw-node.sh).
 *
 * Se ejecuta DENTRO del rootfs Alpine vía proot, DESPUÉS del Grupo 1.
 */
object FrameworkInstallScript {

    fun generate(): String {
        return """
            set +e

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

            . /etc/profile.d/openclaw-node.sh 2>/dev/null || true

            # ── PHASE: nodejs + npm ────────────────────────────────────────────
            if phase_done nodejs && phase_done npm; then
                phase_skip nodejs "Node.js ya instalado (@@(node --version 2>/dev/null || echo '?'))"
                phase_skip npm    "npm ya instalado"
            else
                phase_start nodejs "Instalando Node.js y npm desde Alpine apk"
                . /etc/profile.d/openclaw-node.sh 2>/dev/null || true

                if apk add --no-cache nodejs npm; then
                    node --version >/dev/null 2>&1 || { phase_err nodejs "node no responde tras apk"; exit 1; }
                    npm  --version >/dev/null 2>&1 || { phase_err npm   "npm no responde tras apk";  exit 1; }
                    phase_ok nodejs "Node.js @@(node --version) instalado vía apk"
                    phase_ok npm    "npm @@(npm --version) instalado vía apk"
                else
                    phase_err nodejs "apk add nodejs npm falló"
                    exit 1
                fi
            fi

            # ── PHASE: pnpm ────────────────────────────────────────────────────
            if phase_done pnpm; then
                phase_skip pnpm "pnpm ya instalado"
            else
                phase_start pnpm "Instalando pnpm@latest-11"
                npm install -g pnpm@latest-11 --no-audit --no-fund --no-update-notifier
                pnpm --version >/dev/null 2>&1 || { phase_err pnpm "pnpm no responde"; exit 1; }
                phase_ok pnpm "pnpm @@(pnpm --version) instalado"
            fi

            echo "GROUP2_DONE"
        """.trimIndent().replace("@@", "$")
    }
}
