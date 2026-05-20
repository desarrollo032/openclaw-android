/**
 * InstallationCard
 * Muestra el estado de las plataformas instalables (Grupo 3) en el dashboard.
 * Si hay plataformas disponibles para instalar, muestra botón de acción.
 */

import { useState, useCallback, useEffect } from 'react';
import { bridge } from '../lib/bridge';
import {
  Puzzle,
  Check,
  RefreshCw,
  Play,
  ChevronDown,
  ChevronUp,
} from 'lucide-react';
import type { PlatformInfo } from '../installer/types';

interface Group2Response {
  groupId: string;
  title: string;
  isComplete: string;
  percent: number;
  done: number;
  total: number;
  isOptional: boolean;
}

interface AvailablePlatformsResponse {
  platforms?: { id: string; name: string; installed: boolean; recommended?: boolean }[];
}

export function InstallationCard() {
  const [groupStatus, setGroupStatus] = useState<Group2Response | null>(null);
  const [platforms, setPlatforms] = useState<PlatformInfo[]>([]);
  const [checking, setChecking] = useState(false);
  const [installing, setInstalling] = useState<string | null>(null);
  const [expanded, setExpanded] = useState(false);

  const check = useCallback(() => {
    if (!bridge.isAvailable()) return;
    setChecking(true);
    try {
      // Get group 2 (platforms) status
      const raw = bridge.callJson<Group2Response>('getGroup2Status');
      if (raw) setGroupStatus(raw);

      // Get available platforms
      const platformsRaw = bridge.callJson<AvailablePlatformsResponse>('getAvailablePlatforms');
      if (platformsRaw?.platforms) {
        setPlatforms(platformsRaw.platforms.map(p => ({
          id: p.id,
          name: p.name,
          installed: p.installed,
          recommended: p.recommended,
        })));
      } else {
        // Fallback: from group status
        setPlatforms([
          { id: 'openclaw', name: 'OpenClaw Core', installed: raw?.isComplete === 'COMPLETE', recommended: true },
        ]);
      }
    } catch { /* */ }
    setChecking(false);
  }, []);

  useEffect(() => { check(); }, [check]);

  const installPlatform = useCallback((id: string) => {
    if (!bridge.isAvailable() || installing) return;
    setInstalling(id);
    try {
      bridge.call('installPlatform', id);
      setPlatforms(prev => prev.map(p => p.id === id ? { ...p, installed: true } : p));
    } catch { /* */ }
    setInstalling(null);
  }, [installing]);

  if (!bridge.isAvailable()) return null;

  const isComplete = groupStatus?.isComplete === 'COMPLETE';
  const anyInstalled = platforms.some(p => p.installed);
  const allInstalled = platforms.length > 0 && platforms.every(p => p.installed);

  return (
    <div className="card p-4">
      <div className="flex items-center justify-between mb-3">
        <div className="flex items-center gap-2.5">
          <div className={`w-9 h-9 rounded-xl flex items-center justify-center ${
            isComplete ? 'bg-green-soft' : 'bg-accent-soft'
          }`}>
            <Puzzle size={17} className={isComplete ? 'text-green' : 'text-accent'} />
          </div>
          <div>
            <div className="text-sm font-semibold text-text-primary">Plataformas</div>
            <div className="text-[10px] text-text-muted mt-0.5">
              {isComplete
                ? `${platforms.length} instalada(s)`
                : anyInstalled
                  ? `${platforms.filter(p => p.installed).length}/${platforms.length}`
                  : 'No instaladas'}
            </div>
          </div>
        </div>
        <div className="flex items-center gap-1">
          <button
            onClick={() => setExpanded(!expanded)}
            className="p-1.5 rounded-lg text-text-muted hover:text-text-primary hover:bg-glass-bg transition-all"
          >
            {expanded ? <ChevronUp size={14} /> : <ChevronDown size={14} />}
          </button>
          <button
            onClick={check}
            className="p-1.5 rounded-lg text-text-muted hover:text-text-primary hover:bg-glass-bg transition-all"
          >
            <RefreshCw size={13} className={checking ? 'animate-spin' : ''} />
          </button>
        </div>
      </div>

      {/* Platform list */}
      {platforms.length > 0 && expanded && (
        <div className="space-y-1.5 mb-3">
          {platforms.map(p => (
            <div key={p.id} className="flex items-center justify-between px-2.5 py-2 rounded-lg bg-glass-bg border border-glass-border">
              <div className="flex items-center gap-2 min-w-0">
                <div className={`w-5 h-5 rounded-md flex items-center justify-center shrink-0 ${
                  p.installed ? 'bg-green-soft' : 'bg-glass-bg'
                }`}>
                  {p.installed
                    ? <Check size={11} className="text-green" />
                    : <Puzzle size={11} className="text-text-dim" />
                  }
                </div>
                <div className="min-w-0">
                  <span className={`text-xs font-medium ${p.installed ? 'text-text-secondary' : 'text-text-muted'}`}>
                    {p.name}
                  </span>
                  {p.recommended && !p.installed && (
                    <span className="ml-1.5 text-[9px] px-1 py-0.5 rounded-full bg-accent-soft text-accent">
                      Recomendado
                    </span>
                  )}
                </div>
              </div>
              {!p.installed && (
                <button
                  onClick={() => installPlatform(p.id)}
                  disabled={installing === p.id}
                  className="btn btn-primary text-[10px] px-2 py-1"
                >
                  <Play size={9} />
                  Instalar
                </button>
              )}
            </div>
          ))}
        </div>
      )}

      {/* Status summary */}
      {platforms.length === 0 ? (
        <div className="flex items-center justify-center py-3">
          <div className="flex items-center gap-2 text-xs text-text-dim">
            <RefreshCw size={12} className="animate-spin" />
            Verificando...
          </div>
        </div>
      ) : expanded ? null : (
        <div className="flex flex-wrap gap-1.5">
          {platforms.map(p => (
            <span key={p.id} className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-medium ${
              p.installed
                ? 'bg-green-soft text-green'
                : 'bg-glass-bg text-text-muted'
            }`}>
              {p.installed ? <Check size={9} /> : <Puzzle size={9} />}
              {p.name}
            </span>
          ))}
        </div>
      )}

      {/* All done state */}
      {allInstalled && (
        <div className="flex items-center justify-center gap-1.5 mt-3 text-xs text-green">
          <Check size={12} />
          Todas las plataformas instaladas
        </div>
      )}
    </div>
  );
}
