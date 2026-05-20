/**
 * installer/constants.ts
 * Constantes compartidas para el sistema de instalación.
 * Centraliza labels de fases, fases salteables y listas de fases.
 */

/** Labels descriptivos para cada fase de instalación */
export const PHASE_LABELS: Record<string, string> = {
  dirs: 'Preparar directorios',
  alpine: 'Descargar Alpine Linux',
  arch: 'Detectar arquitectura',
  apk_repos: 'Configurar repositorios apk',
  apk_update: 'Actualizar índice de paquetes',
  sys_deps: 'Instalar dependencias base',
  nodejs: 'Instalar Node.js desde Alpine',
  npm: 'Instalar npm desde Alpine',
  pnpm: 'Instalar pnpm via corepack',
  pnpm_env: 'Configurar entorno pnpm',
  versions: 'Verificar versiones',
  openclaw: 'Instalar OpenClaw',
  onboard: 'Configuración inicial',
  verify: 'Verificación final',
};

/** Fases que el usuario puede saltar si fallan */
export const SKIPPABLE_PHASES = new Set([
  'sys_deps', 'nodejs', 'npm', 'pnpm', 'pnpm_env',
  'versions', 'openclaw', 'onboard', 'verify',
]);

/** Fases del grupo único de entorno (Alpine + Node.js + npm + pnpm) */
export const ENV_PHASES = [
  'dirs',
  'alpine',
  'arch',
  'apk_repos',
  'apk_update',
  'sys_deps',
  'nodejs',
  'npm',
  'pnpm',
  'pnpm_env',
  'versions',
];

/** Todas las fases conocidas del sistema */
export const ALL_PHASES = [
  'dirs',
  'alpine',
  'arch',
  'apk_repos',
  'apk_update',
  'sys_deps',
  'nodejs',
  'npm',
  'pnpm',
  'pnpm_env',
  'versions',
  'openclaw',
  'onboard',
  'verify',
];
