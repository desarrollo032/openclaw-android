package com.openclaw.android.installer.group1

import com.openclaw.android.proot.AlpineDownloader
import com.openclaw.android.proot.InstallScript

/**
 * BaseInstallScript — Script del Grupo 1: Entorno base Alpine.
 *
 * Fases: arch, apk_repos, apk_update, sys_deps, env_setup
 *
 * Prepara Alpine Linux con DNS, repositorios APK, dependencias mínimas
 * de runtime (bash, ca-certificates, libstdc++, libgcc, curl, tar, xz)
 * y configura el entorno de perfil (env vars, wrappers, cwd fix).
 *
 * Se ejecuta DENTRO del rootfs Alpine vía proot.
 */
object BaseInstallScript {

    private const val NODE_VERSION = "22.22.0"

    private fun apkVersionBranch(alpineVersion: String): String =
        "v" + alpineVersion.substringBeforeLast('.')

    fun generate(
        alpineVersion: String = AlpineDownloader.ALPINE_VERSION
    ): String {
        val apkBranch = apkVersionBranch(alpineVersion)

        return """
            set +e

            # Alpine Version: $alpineVersion ($apkBranch)
            NODE_VERSION="$NODE_VERSION"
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

            # ── DNS / Repos / APK helpers ──────────────────────────────────────

            configure_dns() {
                mkdir -p /etc /etc/apk /etc/ssl/certs /var/cache/apk /tmp /var/tmp /run
                cat > /etc/resolv.conf << 'DNSEOF'
            nameserver 1.1.1.1
            nameserver 8.8.8.8
            nameserver 9.9.9.9
            options timeout:2 attempts:3 rotate
            DNSEOF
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
                if run_log apk update; then
                    return 0
                fi
                for mirror in dl-cdn.alpinelinux.org uk.alpinelinux.org dl-2.alpinelinux.org; do
                    for scheme in http https; do
                        phase_step apk_update "Reintentando apk update con @@{scheme}://@@{mirror}"
                        configure_repos "@@scheme" "@@mirror"
                        if run_log apk update; then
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

            xz_works() {
                command -v xz >/dev/null 2>&1 || return 1
                echo "" | xz -z -c >/dev/null 2>&1 || return 1
                return 0
            }

            verify_sha() {
                sums="@@1"
                file="@@2"
                name="@@3"
                expected="@@(grep -F " @@name" "@@sums" 2>/dev/null | awk '{print @@1}' | head -n 1)"
                actual="@@(sha256sum "@@file" 2>/dev/null | awk '{print @@1}')"
                [ -n "@@expected" ] && [ "@@expected" = "@@actual" ]
            }

            # ── Environment setup (shared by Group 2 & 3) ─────────────────────

            write_cwd_fix() {
                mkdir -p /root/.openclaw
                cat > /root/.openclaw/proot-cwd-fix.cjs << 'JSEOF'
            'use strict';
            const rawCwd = process.cwd.bind(process);
            const rawChdir = process.chdir.bind(process);
            process.cwd = function openclawPatchedCwd() {
              try { return rawCwd(); }
              catch (error) {
                if (error && (error.code === 'ENOSYS' || error.errno === -38)) {
                  return process.env.PWD || process.env.INIT_CWD || process.env.HOME || '/root';
                }
                throw error;
              }
            };
            process.chdir = function openclawPatchedChdir(dir) {
              rawChdir(dir);
              try { process.env.PWD = rawCwd(); } catch (_) { process.env.PWD = dir || process.env.PWD || '/root'; }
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
            export NODE_TLS_REJECT_UNAUTHORIZED="0"
            export OPENCLAW_HOME="/data/home/.openclaw"
            export TMPDIR="/root/tmp"
            if [ -d /data/home/.openclaw/tmp ]; then
                export TMPDIR="/data/home/.openclaw/tmp"
            fi
            if [ -f /root/.openclaw/proot-cwd-fix.cjs ]; then
                case " @@{NODE_OPTIONS:-} " in
                    *" --require /root/.openclaw/proot-cwd-fix.cjs "*) ;;
                    *) export NODE_OPTIONS="@@{NODE_OPTIONS:-} --require /root/.openclaw/proot-cwd-fix.cjs" ;;
                esac
            fi
            ENVEOF
                cat > /usr/local/etc/npmrc << 'NPMEOF'
            prefix=/usr/local
            cache=/root/tmp/npm-cache
            fund=false
            audit=false
            update-notifier=false
            strict-ssl=false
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

            # ── PHASE 1: Architecture ──────────────────────────────────────────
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

            # ── PHASE 2: DNS + APK repositories ────────────────────────────────
            if phase_done apk_repos; then
                phase_skip apk_repos "Repositorios ya configurados"
            else
                phase_start apk_repos "Configurando DNS y repositorios apk"
                configure_dns
                configure_repos http dl-cdn.alpinelinux.org
                [ -s /etc/apk/repositories ] || { phase_err apk_repos "/etc/apk/repositories vacio"; exit 1; }
                phase_ok apk_repos "Repositorios apk listos"
            fi

            # ── PHASE 3: APK index refresh ─────────────────────────────────────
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

            # ── PHASE 4: Runtime dependencies ──────────────────────────────────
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
                # Ensure CA certificates bundle exists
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
                        cat /etc/ssl/certs/*.pem 2>/dev/null > "@@ca_file" || true
                    fi
                    [ -s "@@ca_file" ] && phase_step sys_deps "ca-certificates.crt reconstruido ($(wc -c < "@@ca_file") bytes)"
                fi
                configure_repos https dl-cdn.alpinelinux.org
                safe_apk_update || { configure_repos http dl-cdn.alpinelinux.org; safe_apk_update || exit 1; }
                phase_ok sys_deps "Dependencias de runtime instaladas"
            fi

            # ── Environment setup for Group 2 ──────────────────────────────────
            write_cwd_fix
            write_node_env

            echo "GROUP1_DONE"
        """.trimIndent().replace("@@", "$")
    }
}
