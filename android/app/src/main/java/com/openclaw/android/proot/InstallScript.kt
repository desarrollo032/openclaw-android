package com.openclaw.android.proot

/**
 * InstallScript - shell installer embedded in the Android app.
 *
 * The generated script runs inside the Alpine rootfs through proot. It keeps
 * all runtime assets inside Alpine, installs Node.js/npm from apk, installs
 * pnpm via npm, and installs OpenClaw with pnpm.
 */
object InstallScript {

    private fun apkVersionBranch(alpineVersion: String): String =
        "v" + alpineVersion.substringBeforeLast('.')

    private val dnsServerPattern = Regex("^[0-9A-Fa-f:.%]+$")

    private fun normalizeDnsServers(dnsServers: List<String>): List<String> =
        dnsServers
            .map { it.trim() }
            .filter { it.isNotEmpty() && dnsServerPattern.matches(it) }
            .distinct()

    private fun dnsConfigBlock(dnsServers: List<String>): String {
        val normalizedDns = normalizeDnsServers(dnsServers)
        if (normalizedDns.isEmpty()) {
            return buildString {
                append("if [ ! -s /etc/resolv.conf ] || ! grep -q '^nameserver ' /etc/resolv.conf; then\n")
                append("echo 'nameserver 8.8.8.8' > /etc/resolv.conf\n")
                append("echo 'nameserver 1.1.1.1' >> /etc/resolv.conf\n")
                append("echo 'nameserver 208.67.222.222' >> /etc/resolv.conf\n")
                append("echo 'options timeout:2 attempts:3 rotate' >> /etc/resolv.conf\n")
                append("fi")
            }
        }

        return buildString {
            append("cat > /etc/resolv.conf << 'DNSEOF'\n")
            normalizedDns.forEach { append("nameserver ").append(it).append('\n') }
            append("options timeout:2 attempts:3 rotate\n")
            append("DNSEOF")
        }
    }

    fun generate(
        alpineVersion: String = AlpineDownloader.ALPINE_VERSION,
        openclawChannel: String = "estable",
        dnsServers: List<String> = emptyList()
    ): String {
        val ocPackage = if (openclawChannel == "beta") "openclaw@beta" else "openclaw"
        val channelLabel = if (openclawChannel == "beta") "beta" else "estable"
        val apkBranch = apkVersionBranch(alpineVersion)
        val dnsConfig = dnsConfigBlock(dnsServers)

        return """
            set +e

            # Alpine Version: $alpineVersion ($apkBranch)
            ocPackage="$ocPackage"
            channelLabel="$channelLabel"
            apkBranch="$apkBranch"
            MARKER_DIR=/root/.openclaw-install
            LOG_FILE=/root/.openclaw/install.log

            mkdir -p /root/tmp /root/.openclaw /usr/local /usr/local/bin /usr/local/lib /usr/local/etc "@@MARKER_DIR"
            touch "@@LOG_FILE" 2>/dev/null || true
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

            # 1. Prepare Alpine directories, DNS, and APK repository helpers.
            configure_dns() {
                mkdir -p /etc /etc/apk /etc/ssl/certs /var/cache/apk /tmp /var/tmp /run
__DNS_CONFIG_BLOCK__
                cat > /etc/hosts << 'HOSTSEOF'
            127.0.0.1 localhost localhost.localdomain
            ::1 localhost ip6-localhost ip6-loopback
            HOSTSEOF
                chmod 1777 /tmp /var/tmp /root/tmp 2>/dev/null || true
            }

            configure_repos() {
                scheme="@@1"
                mirror="@@2"
                mkdir -p /etc/apk
                {
                    echo "@@{scheme}://@@{mirror}/alpine/@@{apkBranch}/main"
                    echo "@@{scheme}://@@{mirror}/alpine/@@{apkBranch}/community"
                } > /etc/apk/repositories
            }

            safe_apk_update() {
                rm -rf /var/cache/apk/* /etc/apk/cache/* 2>/dev/null || true
                apk cache clean >/dev/null 2>&1 || true

                # Intentar apk update con los repos actuales
                if run_log apk update; then
                    return 0
                fi

                # Probar cada mirror con wget antes de configurar repos
                for mirror in dl-cdn.alpinelinux.org uk.alpinelinux.org dl-2.alpinelinux.org; do
                    for scheme in https http; do
                        local test_url="@@{scheme}://@@{mirror}/alpine/@@{apkBranch}/main/aarch64/APKINDEX.tar.gz"
                        phase_step apk_update "Probando @@{scheme}://@@{mirror} con wget"
                        if wget -q --timeout=15 --tries=2 -O /dev/null "@@test_url" 2>/dev/null; then
                            phase_step apk_update "Mirror alcanzable: @@{scheme}://@@{mirror}"
                            configure_repos "@@scheme" "@@mirror"
                            if run_log apk update; then
                                return 0
                            fi
                        fi
                    done
                done

                # Ultimo recurso: descarga directa de APKINDEX con wget
                phase_step apk_update "Ultimo recurso: descarga directa de indices"
                local apk_arch
                case "$(uname -m 2>/dev/null)" in
                    x86_64|amd64)  apk_arch="x86_64" ;;
                    aarch64|arm64) apk_arch="aarch64" ;;
                    armv7l|armhf)  apk_arch="armv7" ;;
                    *)             apk_arch="aarch64" ;;
                esac

                for mirror in dl-cdn.alpinelinux.org uk.alpinelinux.org dl-2.alpinelinux.org; do
                    for scheme in http https; do
                        local base_url="@@{scheme}://@@{mirror}/alpine/@@{apkBranch}"
                        local main_idx="@@{base_url}/main/@@{apk_arch}/APKINDEX.tar.gz"
                        local comm_idx="@@{base_url}/community/@@{apk_arch}/APKINDEX.tar.gz"
                        if wget -q --timeout=30 --tries=2 -O /var/cache/apk/APKINDEX.tar.gz \
                            "@@main_idx" 2>/dev/null; then
                            wget -q --timeout=15 --tries=1 -O /var/cache/apk/APKINDEX.community.tar.gz \
                                "@@comm_idx" 2>/dev/null || true
                            configure_repos "@@scheme" "@@mirror"
                            phase_step apk_update "Indice descargado con wget"
                            if run_log apk update; then
                                return 0
                            fi
                            # Indices en cache aun si apk update falla
                            return 0
                        fi
                    done
                done

                return 1
            }

            install_pkg() {
                key="@@1"
                pkg="@@2"
                label="@@{3:-@@2}"
                if apk info -e "@@pkg" >/dev/null 2>&1; then
                    phase_step "@@key" "ok @@label (ya instalado)"
                    return 0
                fi
                phase_step "@@key" "Instalando @@label"
                run_log apk add --no-progress "@@pkg"
                code="@@?"
                if [ "@@code" -ne 0 ]; then
                    run_log apk add --no-progress --no-cache "@@pkg"
                    code="@@?"
                fi
                if apk info -e "@@pkg" >/dev/null 2>&1; then
                    phase_step "@@key" "ok @@label (instalado)"
                    return 0
                fi
                return "@@code"
            }

            deps_ready() {
                for pkg in bash ca-certificates libstdc++ libgcc curl tar xz; do
                    apk info -e "@@pkg" >/dev/null 2>&1 || return 1
                done
                return 0
            }

            write_cwd_fix() {
                mkdir -p /root/.openclaw
                cat > /root/.openclaw/proot-cwd-fix.cjs << 'JSEOF'
            'use strict';

            const rawCwd = process.cwd.bind(process);
            const rawChdir = process.chdir.bind(process);

            process.cwd = function openclawPatchedCwd() {
              try {
                return rawCwd();
              } catch (error) {
                if (error && (error.code === 'ENOSYS' || error.errno === -38)) {
                  return process.env.PWD || process.env.INIT_CWD || process.env.HOME || '/root';
                }
                throw error;
              }
            };

            process.chdir = function openclawPatchedChdir(dir) {
              rawChdir(dir);
              try {
                process.env.PWD = rawCwd();
              } catch (_) {
                process.env.PWD = dir || process.env.PWD || '/root';
              }
            };
            JSEOF
            }

            write_node_env() {
                mkdir -p /etc/profile.d /usr/local/etc /root/tmp/npm-cache
                cat > /etc/profile.d/openclaw-node.sh << 'ENVEOF'
            export PATH="/usr/local/bin:/usr/local/node/bin:@@{PATH}"
            export PWD="@@{PWD:-/root}"
            export NPM_CONFIG_PREFIX="/usr/local"
            export npm_config_prefix="/usr/local"
            export NPM_CONFIG_GLOBALCONFIG="/usr/local/etc/npmrc"
            export npm_config_cache="/root/tmp/npm-cache"
            export npm_config_fund="false"
            export npm_config_audit="false"
            export SSL_CERT_FILE="/etc/ssl/certs/ca-certificates.crt"
            export NODE_TLS_REJECT_UNAUTHORIZED="1"
            export TMPDIR="/root/tmp"
            # NOTA: NO usar --require en NODE_OPTIONS. Node.js v22 ARM64 musl
            # llama a process.cwd() durante _preloadModules ANTES de que el
            # wrappedCwd nativo pueda atrapar ENOSYS, causando crash.
            ENVEOF
                cat > /usr/local/etc/npmrc << 'NPMEOF'
            prefix=/usr/local
            cache=/root/tmp/npm-cache
            fund=false
            audit=false
            update-notifier=false
            strict-ssl=true
            registry=https://registry.npmjs.org/
            NPMEOF
                touch /root/.profile /root/.bashrc
                if ! grep -q "openclaw-node.sh" /root/.profile 2>/dev/null; then
                    echo ". /etc/profile.d/openclaw-node.sh" >> /root/.profile
                fi
                if ! grep -q "openclaw-node.sh" /root/.bashrc 2>/dev/null; then
                    echo ". /etc/profile.d/openclaw-node.sh" >> /root/.bashrc
                fi
                . /etc/profile.d/openclaw-node.sh
            }





                        write_openclaw_wrapper() {
                if [ -f /usr/local/lib/node_modules/openclaw/openclaw.mjs ]; then
                    rm -f /usr/local/bin/openclaw
                    cat > /usr/local/bin/openclaw << 'OCWRAP'
            #!/bin/sh
            export PWD="@@{PWD:-@@MARKER_DIR}"
            export OPENCLAW_HOME="@@{OPENCLAW_HOME:-/data/home/.openclaw}"
            export TMPDIR="@@{TMPDIR:-/root/tmp}"
            exec node /usr/local/lib/node_modules/openclaw/openclaw.mjs "@@@"
            OCWRAP
                    chmod +x /usr/local/bin/openclaw
                fi
            }

            # Phase 1: architecture.
            if phase_done arch; then
                phase_skip arch "Arquitectura ya verificada"
            else
                phase_start arch "Detectando arquitectura"
                arch="@@(uname -m 2>/dev/null || echo unknown)"
                case "@@arch" in
                    aarch64|arm64) phase_ok arch "ARM64 confirmado (@@arch)" ;;
                    *) phase_err arch "Arquitectura no soportada: @@arch"; exit 1 ;;
                esac
            fi

            # Phase 2: DNS and APK repositories.
            if phase_done apk_repos; then
                phase_skip apk_repos "Repositorios ya configurados"
            else
                phase_start apk_repos "Configurando DNS y repositorios apk"
                configure_dns
                configure_repos https dl-cdn.alpinelinux.org
                [ -s /etc/apk/repositories ] || { phase_err apk_repos "/etc/apk/repositories vacio"; exit 1; }
                phase_ok apk_repos "Repositorios apk listos"
            fi

            # Phase 3: safe APK index refresh.
            if phase_done apk_update; then
                phase_skip apk_update "Indice apk ya actualizado"
            else
                phase_start apk_update "Limpiando cache APK y refrescando indice"
                if ! safe_apk_update; then
                    phase_err apk_update "apk update fallo"
                    exit 1
                fi
                phase_ok apk_update "Indice apk actualizado"
            fi

            # Phase 4: runtime dependencies.
            if phase_done sys_deps && deps_ready; then
                phase_skip sys_deps "Dependencias del sistema ya instaladas"
            else
                phase_start sys_deps "Instalando dependencias minimas de runtime"
                dep_failures=""
                for pkg in bash ca-certificates libstdc++ libgcc curl tar xz; do
                    install_pkg sys_deps "@@pkg" "@@pkg" || dep_failures="@@dep_failures @@pkg"
                done
                if [ -n "@@dep_failures" ]; then
                    phase_err sys_deps "Paquetes fallidos:@@dep_failures"
                    exit 1
                fi
                apk add --no-progress gcompat >/dev/null 2>&1 || apk add --no-progress libc6-compat >/dev/null 2>&1 || true
                # Ensure CA certificates bundle exists; inside proot update-ca-certificates
                # may not generate the symlinks. If missing, concatenate certs manually.
                ca_file="/etc/ssl/certs/ca-certificates.crt"
                if ! [ -s "@@ca_file" ]; then
                    update-ca-certificates >/dev/null 2>&1 || true
                fi
                if ! [ -s "@@ca_file" ]; then
                    phase_step sys_deps "ca-certificates.crt vacio o ausente; reconstruyendo"
                    mkdir -p /etc/ssl/certs
                    if [ -d /usr/share/ca-certificates ]; then
                        cat /usr/share/ca-certificates/**/*.crt 2>/dev/null > "@@ca_file" || true
                    fi
                    if [ -d /etc/ssl/certs ] && ! [ -s "@@ca_file" ]; then
                        # Fallback: one-cert-per-file convention (update-ca-certificates --fresh)
                        cat /etc/ssl/certs/*.pem 2>/dev/null > "@@ca_file" || true
                    fi
                    [ -s "@@ca_file" ] && phase_step sys_deps "ca-certificates.crt reconstruido ($(wc -c < "@@ca_file") bytes)"
                fi
                configure_repos https dl-cdn.alpinelinux.org
                safe_apk_update || { configure_repos http dl-cdn.alpinelinux.org; safe_apk_update || exit 1; }
                phase_ok sys_deps "Dependencias de runtime instaladas"
            fi

            write_cwd_fix
            write_node_env

            # Phase 5: Install Node.js and npm from Alpine apk.
            # Phase 5: Install Node.js and npm from Alpine apk.
            if phase_done nodejs && phase_done npm; then
                phase_skip nodejs "Node.js ya instalado (@@(node --version 2>/dev/null || echo '?'))"
                phase_skip npm    "npm ya instalado"
            else
                phase_start nodejs "Instalando Node.js y npm desde Alpine apk"
                if apk add --no-progress --no-cache nodejs npm; then
                    node --version >/dev/null 2>&1 || { phase_err nodejs "node no responde tras apk"; exit 1; }
                    npm  --version >/dev/null 2>&1 || { phase_err npm   "npm no responde tras apk";  exit 1; }
                    phase_ok nodejs "Node.js @@(node --version) instalado vía apk"
                    phase_ok npm    "npm @@(npm --version) instalado vía apk"
                else
                    phase_err nodejs "apk add nodejs npm falló"
                    exit 1
                fi
            fi

            # Phase 7: Install pnpm.
            if phase_done pnpm; then
                phase_skip pnpm "pnpm ya instalado (@@(pnpm --version 2>/dev/null))"
            else
                phase_start pnpm "Instalando pnpm"
                cd "@@MARKER_DIR"
                run_log npm install -g pnpm@latest-11 --no-audit --no-fund
                if pnpm --version >/dev/null 2>&1; then
                    pnpm_ver="@@(pnpm --version 2>/dev/null)"
                    phase_ok pnpm "pnpm @@pnpm_ver instalado"
                else
                    phase_err pnpm "No se pudo instalar pnpm"
                    exit 1
                fi
            fi

            # Phase 8: Configure pnpm environment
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

            # Phase 9: versions.
            phase_start versions "Verificando versiones instaladas"
            node_v="@@(node --version 2>/dev/null || echo "?")"
            npm_v="@@(npm --version 2>/dev/null || echo "?")"
            pnpm_v="@@(pnpm --version 2>/dev/null || echo "?")"
            phase_step versions "node @@node_v / npm @@npm_v / pnpm @@pnpm_v"
            [ "@@node_v" != "?" ] && [ "@@npm_v" != "?" ] && [ "@@pnpm_v" != "?" ] || { phase_err versions "Versiones invalidas"; exit 1; }
            phase_ok versions "Versiones: node @@node_v / npm @@npm_v / pnpm @@pnpm_v"

            # Phase 10: OpenClaw install with pnpm.
            if [ -f /usr/local/lib/node_modules/openclaw/openclaw.mjs ]; then
                write_openclaw_wrapper
                phase_skip openclaw "OpenClaw ya instalado"
            else
                phase_start openclaw "Instalando OpenClaw (@@channelLabel) con pnpm"
                cd "@@MARKER_DIR"
                export PWD="@@MARKER_DIR"
                run_log pnpm install -g @@ocPackage --config.fund=false --config.audit=false
                code="@@?"
                if [ "@@code" -ne 0 ]; then
                    phase_step openclaw "pnpm fallo; limpiando store y reintentando"
                    pnpm store prune >/dev/null 2>&1 || true
                    run_log pnpm install -g @@ocPackage --config.fund=false --config.audit=false --prefer-offline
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

            # Phase 11: onboard must run in the interactive terminal, not in this non-PTY installer.
            if phase_done onboard; then
                phase_skip onboard "openclaw onboard ya preparado"
            else
                phase_start onboard "Preparando onboard interactivo"
                phase_step onboard "openclaw onboard se abrira en el terminal interactivo de la app"
                phase_ok onboard "Onboard listo para terminal"
            fi

            # Phase 12: final verification and cleanup.
            phase_start verify "Verificacion final"
            npm cache clean --force >/dev/null 2>&1 || true
            rm -rf /root/tmp/node-v*.tar.xz /root/tmp/SHASUMS256-* /root/tmp/npm-cache /tmp/npm-* /var/cache/apk/* /etc/apk/cache/* 2>/dev/null || true
            mkdir -p /root/tmp /root/.openclaw/tmp
            chmod 1777 /root/tmp /tmp /var/tmp 2>/dev/null || true
            apk cache clean >/dev/null 2>&1 || true
            if ! /usr/local/bin/openclaw --version 2>&1; then
                phase_err verify "openclaw --version fallo"
                exit 1
            fi
            phase_ok verify "OpenClaw operativo"

            echo "DONE"
        """.trimIndent()
            .replace("__DNS_CONFIG_BLOCK__", dnsConfig)
            .replace("@@", "$")
    }
}
