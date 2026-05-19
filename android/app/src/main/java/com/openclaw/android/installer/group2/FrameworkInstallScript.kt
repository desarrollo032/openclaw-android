package com.openclaw.android.installer.group2

import com.openclaw.android.installer.group1.BaseInstallScript

/**
 * FrameworkInstallScript — Script del Grupo 2: Frameworks y librerías.
 *
 * Fases: nodejs, npm, pnpm, pnpm_env, versions
 *
 * Instala Node.js manual (desde nodejs.org), npm, pnpm, configura wrappers
 * y verifica versiones. Asume que el Grupo 1 (BaseInstallScript) ya ejecutó
 * write_cwd_fix y write_node_env.
 *
 * Se ejecuta DENTRO del rootfs Alpine vía proot, DESPUÉS del Grupo 1.
 */
object FrameworkInstallScript {

    private const val NODE_VERSION = "22.22.0"

    fun generate(): String {
        return """
            set +e

            NODE_VERSION="$NODE_VERSION"
            MARKER_DIR=/root/.openclaw-install
            NODE_LINK=/usr/local/node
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

            # ── Node.js helpers ────────────────────────────────────────────────

            download_file() {
                url="@@1"
                out="@@2"
                rm -f "@@out"
                if command -v curl >/dev/null 2>&1; then
                    run_log curl -4 -fL --retry 3 --retry-delay 2 --connect-timeout 20 --max-time 600 "@@url" -o "@@out" && return 0
                    run_log curl -4 -fkL --retry 3 --retry-delay 2 --connect-timeout 20 --max-time 600 "@@url" -o "@@out" && return 0
                fi
                if command -v wget >/dev/null 2>&1; then
                    run_log wget -4 -O "@@out" "@@url" >/dev/null 2>&1 || run_log wget -O "@@out" "@@url" && return 0
                    run_log wget -4 --no-check-certificate -O "@@out" "@@url" >/dev/null 2>&1 || run_log wget --no-check-certificate -O "@@out" "@@url" && return 0
                fi
                return 1
            }

            verify_sha() {
                sums="@@1"
                file="@@2"
                name="@@3"
                expected="@@(grep -F " @@name" "@@sums" 2>/dev/null | awk '{print @@1}' | head -n 1)"
                actual="@@(sha256sum "@@file" 2>/dev/null | awk '{print @@1}')"
                [ -n "@@expected" ] && [ "@@expected" = "@@actual" ]
            }

            xz_works() {
                command -v xz >/dev/null 2>&1 || return 1
                echo "" | xz -z -c >/dev/null 2>&1 || return 1
                return 0
            }

            fix_node_shebang() {
                f="@@1"
                [ -e "@@f" ] || return 0
                real="@@(readlink -f "@@f" 2>/dev/null || echo "@@f")"
                [ -f "@@real" ] || return 0
                first="@@(head -n 1 "@@real" 2>/dev/null)"
                case "@@first" in
                    "#!/usr/bin/env node"*|"#!/usr/bin/env -S node"*)
                        sed -i '1s|^#!.*env .*node.*|#!/usr/bin/node|' "@@real" 2>/dev/null || true
                        ;;
                esac
            }

            write_node_wrappers() {
                rm -f /usr/local/bin/node /usr/local/bin/npm /usr/local/bin/npx /usr/local/bin/corepack /usr/bin/node
                # Determine node location (manual install or apk)
                if [ -x /usr/local/node/bin/node ]; then
                    ln -sfn /usr/local/node/bin/node /usr/local/bin/node || return 1
                elif command -v node >/dev/null 2>&1; then
                    mkdir -p /usr/local/bin
                    ln -sfn "@@(command -v node)" /usr/local/bin/node || return 1
                else
                    return 1
                fi
                ln -sfn /usr/local/bin/node /usr/bin/node || return 1

                # npm: use system npm if available (apk), otherwise create wrapper
                if command -v npm >/dev/null 2>&1 && ! [ -f /usr/local/bin/npm ]; then
                    ln -sfn "@@(command -v npm)" /usr/local/bin/npm 2>/dev/null || true
                elif [ -f /usr/local/node/lib/node_modules/npm/bin/npm-cli.js ] && ! command -v npm >/dev/null 2>&1; then
                    fix_node_shebang /usr/local/node/lib/node_modules/npm/bin/npm-cli.js
                    cat > /usr/local/bin/npm << 'NPMWRAP'
            #!/bin/sh
            export PWD="@@{PWD:-@@MARKER_DIR}"
            export NPM_CONFIG_PREFIX="@@{NPM_CONFIG_PREFIX:-/usr/local}"
            export npm_config_prefix="@@{npm_config_prefix:-/usr/local}"
            export npm_config_cache="@@{npm_config_cache:-/root/tmp/npm-cache}"
            if [ -f /root/.openclaw/proot-cwd-fix.cjs ]; then
                case " @@{NODE_OPTIONS:-} " in
                    *" --require /root/.openclaw/proot-cwd-fix.cjs "*) ;;
                    *) export NODE_OPTIONS="@@{NODE_OPTIONS:-} --require /root/.openclaw/proot-cwd-fix.cjs" ;;
                esac
            fi
            exec /usr/local/bin/node /usr/local/node/lib/node_modules/npm/bin/npm-cli.js "@@@"
            NPMWRAP
                    chmod +x /usr/local/bin/npm
                fi

                if [ -f /usr/local/node/lib/node_modules/npm/bin/npx-cli.js ]; then
                    fix_node_shebang /usr/local/node/lib/node_modules/npm/bin/npx-cli.js
                    cat > /usr/local/bin/npx << 'NPXWRAP'
            #!/bin/sh
            export PWD="@@{PWD:-@@MARKER_DIR}"
            if [ -f /root/.openclaw/proot-cwd-fix.cjs ]; then
                case " @@{NODE_OPTIONS:-} " in
                    *" --require /root/.openclaw/proot-cwd-fix.cjs "*) ;;
                    *) export NODE_OPTIONS="@@{NODE_OPTIONS:-} --require /root/.openclaw/proot-cwd-fix.cjs" ;;
                esac
            fi
            exec /usr/local/bin/node /usr/local/node/lib/node_modules/npm/bin/npx-cli.js "@@@"
            NPXWRAP
                    chmod +x /usr/local/bin/npx
                fi

                if [ -f /usr/local/node/bin/corepack ]; then
                    ln -sfn /usr/local/node/bin/corepack /usr/local/bin/corepack
                    fix_node_shebang /usr/local/bin/corepack
                fi

                if [ -f /usr/local/lib/node_modules/pnpm/bin/pnpm.cjs ]; then
                    fix_node_shebang /usr/local/lib/node_modules/pnpm/bin/pnpm.cjs
                    cat > /usr/local/bin/pnpm << 'PNPMWRAP'
            #!/bin/sh
            export PWD="@@{PWD:-@@MARKER_DIR}"
            if [ -f /root/.openclaw/proot-cwd-fix.cjs ]; then
                case " @@{NODE_OPTIONS:-} " in
                    *" --require /root/.openclaw/proot-cwd-fix.cjs "*) ;;
                    *) export NODE_OPTIONS="@@{NODE_OPTIONS:-} --require /root/.openclaw/proot-cwd-fix.cjs" ;;
                esac
            fi
            exec /usr/bin/node /usr/local/lib/node_modules/pnpm/bin/pnpm.cjs "@@@"
            PNPMWRAP
                    chmod +x /usr/local/bin/pnpm
                fi

                if [ -f /usr/local/lib/node_modules/pnpm/bin/pnpx.cjs ]; then
                    fix_node_shebang /usr/local/lib/node_modules/pnpm/bin/pnpx.cjs
                    cat > /usr/local/bin/pnpx << 'PNPXWRAP'
            #!/bin/sh
            export PWD="@@{PWD:-@@MARKER_DIR}"
            if [ -f /root/.openclaw/proot-cwd-fix.cjs ]; then
                case " @@{NODE_OPTIONS:-} " in
                    *" --require /root/.openclaw/proot-cwd-fix.cjs "*) ;;
                    *) export NODE_OPTIONS="@@{NODE_OPTIONS:-} --require /root/.openclaw/proot-cwd-fix.cjs" ;;
                esac
            fi
            exec /usr/bin/node /usr/local/lib/node_modules/pnpm/bin/pnpx.cjs "@@@"
            PNPXWRAP
                    chmod +x /usr/local/bin/pnpx
                fi
                return 0
            }

            test_node_runtime() {
                export PWD="@@{PWD:-@@MARKER_DIR}"
                export NODE_OPTIONS="--require /root/.openclaw/proot-cwd-fix.cjs"
                /usr/local/bin/node --version >/dev/null 2>&1 || return 1
                /usr/local/bin/node -e "process.stdout.write(process.cwd())" >/dev/null 2>&1 || return 1
                /usr/local/bin/npm --version >/dev/null 2>&1 || return 1
                return 0
            }

            manual_node_ready() {
                [ -x /usr/local/bin/node ] || return 1
                [ -x /usr/local/bin/npm ] || return 1
                case "@@(readlink -f /usr/local/bin/node 2>/dev/null)" in
                    /usr/local/node/*|/usr/local/node-v*) ;;
                    *) return 1 ;;
                esac
                test_node_runtime
            }

            install_node_candidate() {
                dist="@@1"
                base="@@2"
                prefix="@@3"
                label="@@4"
                sums="/root/tmp/SHASUMS256-@@{dist}.txt"
                phase_step nodejs "Descargando Node.js @@NODE_VERSION ARM64 (@@label)"
                download_file "@@base/SHASUMS256.txt" "@@sums" || return 1
                tarball=""
                if download_file "@@base/@@{dist}.tar.gz" "/root/tmp/@@{dist}.tar.gz"; then
                    tarball="/root/tmp/@@{dist}.tar.gz"
                elif xz_works && download_file "@@base/@@{dist}.tar.xz" "/root/tmp/@@{dist}.tar.xz"; then
                    tarball="/root/tmp/@@{dist}.tar.xz"
                else
                    phase_step nodejs "No se pudo descargar Node.js (@@label)"
                    return 1
                fi
                verify_sha "@@sums" "@@tarball" "@@{dist}.tar.@@{tarball##*.}" || {
                    phase_step nodejs "Checksum invalido para @@tarball"
                    return 1
                }
                rm -rf "@@prefix.tmp" "@@prefix"
                mkdir -p "@@prefix.tmp" || return 1
                case "@@tarball" in
                  *.tar.xz)
                    if xz_works; then
                      xz -dc "@@tarball" | tar -x -C "@@prefix.tmp" --strip-components=1 >> "@@LOG_FILE" 2>&1 || {
                        phase_step nodejs "Fallo xz|tar; reintentando con tar -xJf"
                        tar -xJf "@@tarball" -C "@@prefix.tmp" --strip-components=1 >> "@@LOG_FILE" 2>&1 || return 1
                      }
                    else
                      tar -xJf "@@tarball" -C "@@prefix.tmp" --strip-components=1 >> "@@LOG_FILE" 2>&1 || return 1
                    fi
                    ;;
                  *.tar.gz)
                    tar -xzf "@@tarball" -C "@@prefix.tmp" --strip-components=1 >> "@@LOG_FILE" 2>&1 || {
                      gzip -dc "@@tarball" | tar -x -C "@@prefix.tmp" --strip-components=1 >> "@@LOG_FILE" 2>&1 || return 1
                    }
                    ;;
                esac
                mv "@@prefix.tmp" "@@prefix" || return 1
                ln -sfn "@@prefix" "@@NODE_LINK" || return 1
                write_node_wrappers || return 1
                test_node_runtime
            }

            # ── PHASE 5: Node.js (Alpine-compatible via apk or musl manual) ─────
            if phase_done nodejs && /usr/local/bin/node --version >/dev/null 2>&1; then
                phase_skip nodejs "Node.js ya instalado (@@(/usr/local/bin/node --version 2>/dev/null))"
            else
                phase_start nodejs "Instalando Node.js compatible con Alpine/proot"

                # METHOD 1: Native Alpine apk (musl-compiled, guaranteed compatible)
                phase_step nodejs "Instalando Node.js vía apk (compatible Alpine)"
                run_log apk add --no-progress nodejs npm
                # Create symlinks for consistency with manual install paths
                mkdir -p /usr/local/bin
                if command -v node >/dev/null 2>&1; then
                    ln -sfn "@@(command -v node)" /usr/local/bin/node 2>/dev/null || true
                    ln -sfn /usr/local/bin/node /usr/bin/node 2>/dev/null || true
                fi
                if command -v npm >/dev/null 2>&1; then
                    ln -sfn "@@(command -v npm)" /usr/local/bin/npm 2>/dev/null || true
                fi

                # METHOD 2: Manual musl build from unofficial-builds (fallback)
                if ! /usr/local/bin/node --version >/dev/null 2>&1; then
                    phase_step nodejs "apk falló; descargando Node.js musl manual"
                    musl_dist="node-v@@{NODE_VERSION}-linux-arm64-musl"
                    musl_base="https://unofficial-builds.nodejs.org/download/release/v@@{NODE_VERSION}"
                    musl_prefix="/usr/local/@@musl_dist"
                    install_node_candidate "@@musl_dist" "@@musl_base" "@@musl_prefix" "musl" || {
                        phase_err nodejs "No se pudo instalar Node.js en Alpine/proot"
                        exit 1
                    }
                fi

                node_ver="@@(/usr/local/bin/node --version 2>/dev/null || echo "?")"
                phase_ok nodejs "Node.js @@node_ver instalado"
            fi

            # ── PHASE 6: npm (bundled with apk or manual Node.js) ───────────────
            if phase_done npm && /usr/local/bin/npm --version >/dev/null 2>&1; then
                phase_skip npm "npm ya disponible (@@(/usr/local/bin/npm --version 2>/dev/null))"
            else
                phase_start npm "Verificando npm"
                # Ensure /usr/local/bin/npm exists (apk installs to /usr/bin/npm)
                if command -v npm >/dev/null 2>&1 && ! [ -x /usr/local/bin/npm ]; then
                    ln -sfn "@@(command -v npm)" /usr/local/bin/npm 2>/dev/null || true
                fi
                write_node_wrappers || true
                npm_ver="@@(/usr/local/bin/npm --version 2>/dev/null || echo "?")"
                [ "@@npm_ver" != "?" ] || { phase_err npm "npm no responde"; exit 1; }
                phase_ok npm "npm @@npm_ver listo"
            fi

            # ── PHASE 7: pnpm ──────────────────────────────────────────────────
            if phase_done pnpm && /usr/local/bin/pnpm --version >/dev/null 2>&1; then
                phase_skip pnpm "pnpm ya instalado (@@(/usr/local/bin/pnpm --version 2>/dev/null))"
            else
                phase_start pnpm "Instalando pnpm"
                cd "@@MARKER_DIR"
                run_log /usr/local/bin/npm install -g pnpm --no-audit --no-fund
                write_node_wrappers || true
                if /usr/local/bin/pnpm --version >/dev/null 2>&1; then
                    pnpm_ver="@@(/usr/local/bin/pnpm --version 2>/dev/null)"
                    phase_ok pnpm "pnpm @@pnpm_ver instalado"
                else
                    phase_err pnpm "No se pudo instalar pnpm"
                    exit 1
                fi
            fi

            # ── PHASE 8: pnpm environment ──────────────────────────────────────
            if phase_done pnpm_env; then
                phase_skip pnpm_env "Entorno pnpm ya configurado"
            else
                phase_start pnpm_env "Configurando entorno pnpm"
                export PNPM_HOME="/usr/local/share/pnpm"
                mkdir -p "@@PNPM_HOME"
                export PATH="@@PNPM_HOME:@@PATH"
                cat > /etc/profile.d/openclaw-pnpm.sh << 'PNPMEOF'
            export PNPM_HOME="/usr/local/share/pnpm"
            export PATH="@@{PNPM_HOME}:@@{PATH}"
            PNPMEOF
                touch /root/.profile /root/.bashrc
                if ! grep -q "openclaw-pnpm.sh" /root/.profile 2>/dev/null; then
                    echo ". /etc/profile.d/openclaw-pnpm.sh" >> /root/.profile
                fi
                if ! grep -q "openclaw-pnpm.sh" /root/.bashrc 2>/dev/null; then
                    echo ". /etc/profile.d/openclaw-pnpm.sh" >> /root/.bashrc
                fi
                phase_ok pnpm_env "Entorno pnpm configurado"
            fi

            # ── PHASE 9: Versions ──────────────────────────────────────────────
            phase_start versions "Verificando versiones instaladas"
            node_v="@@(/usr/local/bin/node --version 2>/dev/null || echo "?")"
            npm_v="@@(/usr/local/bin/npm --version 2>/dev/null || echo "?")"
            pnpm_v="@@(/usr/local/bin/pnpm --version 2>/dev/null || echo "?")"
            phase_step versions "node @@node_v / npm @@npm_v / pnpm @@pnpm_v"
            [ "@@node_v" != "?" ] && [ "@@npm_v" != "?" ] && [ "@@pnpm_v" != "?" ] || { phase_err versions "Versiones invalidas"; exit 1; }
            phase_ok versions "Versiones: node @@node_v / npm @@npm_v / pnpm @@pnpm_v"

            echo "GROUP2_DONE"
        """.trimIndent().replace("@@", "$")
    }
}
