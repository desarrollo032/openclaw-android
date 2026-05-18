/**
 * LogViewer
 * Visor de logs en vivo tipo terminal, con auto-scroll y número máximo de líneas.
 */

import { useEffect, useRef } from 'react';

interface LogViewerProps {
  lines: string[];
  maxHeight?: string;
  placeholder?: string;
  className?: string;
}

export function LogViewer({
  lines,
  maxHeight = '140px',
  placeholder = 'Esperando salida del instalador…',
  className = '',
}: LogViewerProps) {
  const endRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    endRef.current?.scrollIntoView({ block: 'end', behavior: 'smooth' });
  }, [lines]);

  return (
    <div
      className={`rounded-xl bg-black/40 border border-glass-border p-2 overflow-y-auto font-mono text-[10px] text-text-muted leading-tight ${className}`}
      style={{ maxHeight }}
    >
      {lines.length === 0 ? (
        <div className="text-text-dim italic">{placeholder}</div>
      ) : (
        lines.map((line, i) => (
          <div key={i} className="break-all whitespace-pre-wrap">
            {line}
          </div>
        ))
      )}
      <div ref={endRef} />
    </div>
  );
}
