import React, { useMemo } from 'react';

interface BackgroundSceneProps {
  freeSpinsMode: boolean;
}

export const BackgroundScene: React.FC<BackgroundSceneProps> = React.memo(({ freeSpinsMode }) => {
  const motes = useMemo(
    () =>
      Array.from({ length: 22 }, (_, i) => ({
        id: i,
        left: `${(i * 4.7 + (i % 3) * 2.1) % 98}%`,
        size: 3 + (i % 4) * 2,
        dur: `${8 + (i % 7) * 1.8}s`,
        delay: `-${(i * 1.1) % 10}s`,
        drift: `${(i % 2 === 0 ? 1 : -1) * (18 + (i % 5) * 12)}px`,
        emerald: i % 3 === 0,
      })),
    []
  );

  return (
    <div className="bg-scene" aria-hidden="true">
      {/* Stepped Ancient Lost Temple Ruins Silhouette */}
      <svg className="bg-temple-silhouette" viewBox="0 0 1400 600" preserveAspectRatio="xMidYMax slice">
        <defs>
          <linearGradient id="ruinGrad" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor={freeSpinsMode ? '#0f766e' : '#2a3d45'} />
            <stop offset="100%" stopColor="#04090c" />
          </linearGradient>
        </defs>
        <path
          d="M0,600 L0,430 L110,430 L130,360 L210,360 L230,290 L330,290 L355,220 L485,220 L515,140 L615,140 L635,85 L765,85 L785,140 L885,140 L915,220 L1045,220 L1070,290 L1170,290 L1190,360 L1270,360 L1290,430 L1400,430 L1400,600 Z"
          fill="url(#ruinGrad)"
        />
        {/* Pillar Silhouettes */}
        <rect x="85" y="150" width="44" height="450" fill="#071217" opacity="0.7" />
        <rect x="1270" y="150" width="44" height="450" fill="#071217" opacity="0.7" />
      </svg>

      <div className="bg-torch-glow left" />
      <div className="bg-torch-glow right" />

      {motes.map((m) => (
        <span
          key={m.id}
          className={`bg-mote ${freeSpinsMode || m.emerald ? 'emerald' : ''}`}
          style={
            {
              left: m.left,
              width: `${m.size}px`,
              height: `${m.size}px`,
              '--dur': m.dur,
              '--delay': m.delay,
              '--drift': m.drift,
            } as React.CSSProperties
          }
        />
      ))}

      <div className="bg-vignette" />
    </div>
  );
});

BackgroundScene.displayName = 'BackgroundScene';
