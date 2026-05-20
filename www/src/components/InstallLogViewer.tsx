/**
 * InstallLogViewer
 * Visor de logs en vivo del instalador, con auto-scroll y límite de líneas.
 * Se suscribe a eventos nativos `onInstallProgress` y actualiza el DOM
 * de forma imperativa para evitar renders masivos en React.
 *
 * @see EnvironmentInstallCard — único consumidor de este componente.
 */

import { useEffect, useRef, useImperativeHandle, forwardRef } from 'react';
import { bridge } from '../lib/bridge';

interface InstallLogViewerProps {
  maxHeight?: string;
  placeholder?: string;
  className?: string;
}

export interface InstallLogViewerRef {
  clear(): void;
}

export const InstallLogViewer = forwardRef<InstallLogViewerRef, InstallLogViewerProps>(({
  maxHeight = '140px',
  placeholder = 'Esperando salida del instalador…',
  className = '',
}, ref) => {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const endRef = useRef<HTMLDivElement | null>(null);
  const placeholderRef = useRef<HTMLDivElement | null>(null);

  const clear = () => {
    if (containerRef.current) {
      const children = Array.from(containerRef.current.children);
      children.forEach((child) => {
        if (child !== placeholderRef.current && child !== endRef.current) {
          child.remove();
        }
      });
      if (placeholderRef.current) {
        placeholderRef.current.style.display = 'block';
      }
    }
  };

  useImperativeHandle(ref, () => ({
    clear,
  }));

  useEffect(() => {
    const handleProgress = (data: unknown) => {
      const e = data as { logLine?: string; message?: string };
      const line = e.logLine || e.message || '';
      if (!line || !containerRef.current) return;

      if (placeholderRef.current) {
        placeholderRef.current.style.display = 'none';
      }

      const div = document.createElement('div');
      div.className = 'break-all whitespace-pre-wrap';
      div.innerText = line;

      if (endRef.current) {
        containerRef.current.insertBefore(div, endRef.current);
      } else {
        containerRef.current.appendChild(div);
      }

      const MAX_LINES = 100;
      const children = Array.from(containerRef.current.children);
      const logDivs = children.filter(
        child => child !== placeholderRef.current && child !== endRef.current,
      );

      if (logDivs.length > MAX_LINES) {
        const toRemove = logDivs.length - MAX_LINES;
        for (let i = 0; i < toRemove; i++) {
          logDivs[i].remove();
        }
      }

      endRef.current?.scrollIntoView({ block: 'end', behavior: 'smooth' });
    };

    const handler = bridge.on('onInstallProgress', handleProgress);

    return () => {
      bridge.off('onInstallProgress', handler);
    };
  }, []);

  return (
    <div
      ref={containerRef}
      className={`rounded-xl bg-black/40 border border-glass-border p-2 overflow-y-auto font-mono text-[10px] text-text-muted leading-tight ${className}`}
      style={{ maxHeight }}
    >
      <div ref={placeholderRef} className="text-text-dim italic">
        {placeholder}
      </div>
      <div ref={endRef} />
    </div>
  );
});

InstallLogViewer.displayName = 'InstallLogViewer';
