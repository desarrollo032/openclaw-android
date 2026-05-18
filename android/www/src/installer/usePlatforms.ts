/**
 * installer/usePlatforms.ts
 * Hook para gestionar plataformas instalables (Grupo 3).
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

/**
 * Hook para gestionar plataformas del Grupo 3.
 * Se conecta al bridge para obtener plataformas disponibles y ejecutar instalaciones.
 */
export function usePlatforms() {
  const [platforms, setPlatforms] = useState<PlatformInfo[]>(DEFAULT_PLATFORMS);
  const [installing, setInstalling] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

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

  useEffect(() => { refresh(); }, [refresh]);

  // Suscribirse a eventos nativos para reflejar el resultado real.
  useEffect(() => {
    if (!bridge.isAvailable()) return;
    const onComplete = () => {
      setInstalling(null);
      setError(null);
      refresh();
    };
    const onErr = (data: unknown) => {
      const d = data as { error?: string } | undefined;
      setInstalling(null);
      setError(d?.error ?? 'Error al instalar plataforma');
    };
    const r1 = on('onInstallComplete', onComplete);
    const r2 = on('onInstallError', onErr);
    return () => {
      off('onInstallComplete', r1);
      off('onInstallError', r2);
    };
  }, [refresh]);

  const install = useCallback((id: string) => {
    if (!bridge.isAvailable() || installing) return;
    setInstalling(id);
    setError(null);
    try {
      // El orquestador real corre en una corrutina y emite onInstallComplete/onInstallError
      // cuando termina. NO marcamos installed=true aquí; esperamos al evento + refresh().
      bridge.call('installPlatform', id);
    } catch (e) {
      setInstalling(null);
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
    install,
    skipAll,
    refresh,
    allInstalled: platforms.length > 0 && platforms.every(p => p.installed),
    anyInstalled: platforms.some(p => p.installed),
  };
}
