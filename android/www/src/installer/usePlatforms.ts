/**
 * installer/usePlatforms.ts
 * Hook para gestionar plataformas instalables (Grupo 3).
 * Extiende: groupStatus, installProgress, auto-refresh, eventos de progreso real.
 */

import { useState, useCallback, useEffect } from 'react';
import { bridge, on, off } from '../lib/bridge';
import type { PlatformInfo } from './types';

const DEFAULT_PLATFORMS: PlatformInfo[] = [
  {
    id: 'openclaw',
    name: 'OpenClaw Core',
    description: 'Asistente de IA local con chat, terminal y agentes',
    installed: false,
    recommended: true,
  },
];

interface GroupStatusResponse {
  groupId: string;
  title: string;
  isComplete: string;
  percent: number;
  done: number;
  total: number;
  isOptional: boolean;
}

interface InstallProgressData {
  target: string;
  progress: number;
  message: string;
}

/** Inicializa plataformas desde el bridge (lazy, solo mount) */
function initPlatforms(): PlatformInfo[] {
  if (!bridge.isAvailable()) return DEFAULT_PLATFORMS;
  try {
    const raw = bridge.callJson<{ platforms?: PlatformInfo[] }>('getAvailablePlatforms');
    if (raw?.platforms && raw.platforms.length > 0) {
      return raw.platforms.map(p => ({
        id: p.id,
        name: p.name,
        description: p.description,
        installed: p.installed,
        recommended: p.recommended,
      }));
    }
  } catch {
    // Bridge not available, use defaults
  }
  return DEFAULT_PLATFORMS;
}

/** Inicializa group status desde el bridge (lazy, solo mount) */
function initGroupStatus(): GroupStatusResponse | null {
  if (!bridge.isAvailable()) return null;
  try {
    return bridge.callJson<GroupStatusResponse>('getGroup2Status');
  } catch {
    return null;
  }
}

/**
 * Hook para gestionar plataformas del Grupo 3.
 * Se conecta al bridge para obtener plataformas disponibles y ejecutar instalaciones.
 * Escucha eventos nativos para reflejar progreso y resultado real.
 */
export function usePlatforms() {
  const [platforms, setPlatforms] = useState<PlatformInfo[]>(initPlatforms);
  const [installing, setInstalling] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [groupStatus, setGroupStatus] = useState<GroupStatusResponse | null>(initGroupStatus);
  const [installProgress, setInstallProgress] = useState<InstallProgressData | null>(null);

  const refresh = useCallback(() => {
    if (!bridge.isAvailable()) return;
    try {
      const raw = bridge.callJson<{ platforms?: PlatformInfo[] }>('getAvailablePlatforms');
      if (raw?.platforms && raw.platforms.length > 0) {
        setPlatforms(prev => {
          const merged = new Map<string, PlatformInfo>();
          for (const p of raw.platforms!) merged.set(p.id, p);
          // Preserve local install state for platforms not yet confirmed
          for (const p of prev) {
            if (!merged.has(p.id)) merged.set(p.id, p);
          }
          return Array.from(merged.values());
        });
      }
    } catch {
      // Bridge not available, use defaults
    }
  }, []);

  const refreshGroupStatus = useCallback(() => {
    if (!bridge.isAvailable()) return;
    try {
      const raw = bridge.callJson<GroupStatusResponse>('getGroup2Status');
      if (raw) setGroupStatus(raw);
    } catch { /* */ }
  }, []);

  // Full refresh: platforms + group status
  const refreshAll = useCallback(() => {
    refresh();
    refreshGroupStatus();
  }, [refresh, refreshGroupStatus]);

  // Suscribirse a eventos nativos para reflejar el resultado real y progreso.
  useEffect(() => {
    if (!bridge.isAvailable()) return;

    const onComplete = () => {
      setInstalling(null);
      setError(null);
      setInstallProgress(null);
      refreshAll();
    };

    const onErr = (data: unknown) => {
      const d = data as { error?: string } | undefined;
      setInstalling(null);
      setInstallProgress(null);
      setError(d?.error ?? 'Error al instalar plataforma');
    };

    const onProgress = (data: unknown) => {
      const d = data as Partial<InstallProgressData>;
      if (d.target) {
        setInstallProgress({ target: d.target, progress: d.progress ?? 0, message: d.message ?? '' });
        // Mark as installing if not already
        setInstalling(prev => prev ?? d.target!);
      }
    };

    const r1 = on('onInstallComplete', onComplete);
    const r2 = on('onInstallError', onErr);
    const r3 = on('install_progress', onProgress);

    return () => {
      off('onInstallComplete', r1);
      off('onInstallError', r2);
      off('install_progress', r3);
    };
  }, [refreshAll]);

  const install = useCallback((id: string) => {
    if (!bridge.isAvailable() || installing) return;
    setInstalling(id);
    setError(null);
    setInstallProgress({ target: id, progress: 0, message: 'Iniciando instalación…' });
    try {
      // El orquestador real corre en una corrutina y emite install_progress/onInstallComplete/onInstallError
      bridge.call('installPlatform', id);
    } catch (e) {
      setInstalling(null);
      setInstallProgress(null);
      setError(`Error al instalar ${id}: ${(e as Error).message}`);
    }
  }, [installing]);

  const skipAll = useCallback(() => {
    setPlatforms(prev => prev.map(p => ({ ...p, installed: false })));
  }, []);

  return {
    platforms,
    installing,
    error,
    groupStatus,
    installProgress,
    install,
    skipAll,
    refresh: refreshAll,
    refreshPlatforms: refresh,
    refreshGroupStatus,
    allInstalled: platforms.length > 0 && platforms.every(p => p.installed),
    anyInstalled: platforms.some(p => p.installed),
  };
}
