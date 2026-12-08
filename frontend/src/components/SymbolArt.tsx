import React from 'react';
import type { SymbolCode } from '../types/slot';

interface SymbolArtProps {
  symbol: SymbolCode;
  className?: string;
}

/**
 * Hand-crafted bespoke SVG artwork for all 10 Lost Slot symbols.
 * Rich metallic bevels, multi-stop gradients, gemstone highlights, and carved temple styling.
 */
export const SymbolArt: React.FC<SymbolArtProps> = React.memo(({ symbol, className = 'symbol-svg' }) => {
  switch (symbol) {
    case 'WILD':
      return (
        <svg viewBox="0 0 120 120" className={className} aria-label="WILD Lost Relic Compass">
          <defs>
            <radialGradient id="wildBg" cx="50%" cy="45%" r="55%">
              <stop offset="0%" stopColor="#134e4a" />
              <stop offset="65%" stopColor="#08242a" />
              <stop offset="100%" stopColor="#041115" />
            </radialGradient>
            <linearGradient id="wildGold" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#fff7c2" />
              <stop offset="45%" stopColor="#f5be49" />
              <stop offset="100%" stopColor="#945b0b" />
            </linearGradient>
            <radialGradient id="wildGem" cx="40%" cy="35%" r="60%">
              <stop offset="0%" stopColor="#ccfbf1" />
              <stop offset="45%" stopColor="#2dd4bf" />
              <stop offset="100%" stopColor="#0f766e" />
            </radialGradient>
          </defs>
          <rect x="6" y="6" width="108" height="108" rx="18" fill="url(#wildBg)" stroke="url(#wildGold)" strokeWidth="4" />
          {/* Outer Compass Ring */}
          <circle cx="60" cy="54" r="36" fill="none" stroke="url(#wildGold)" strokeWidth="5" />
          <circle cx="60" cy="54" r="29" fill="none" stroke="#2dd4bf" strokeWidth="1.5" strokeDasharray="4 4" opacity="0.7" />
          {/* 8-Pointed Relic Compass Star */}
          <polygon points="60,14 67,47 100,54 67,61 60,94 53,61 20,54 53,47" fill="url(#wildGold)" stroke="#4c2c04" strokeWidth="1.5" />
          <polygon points="36,30 57,49 84,30 65,54 84,78 60,59 36,78 55,54" fill="#d97706" opacity="0.85" />
          {/* Glowing Cyan Core */}
          <circle cx="60" cy="54" r="13" fill="url(#wildGem)" stroke="#fff7c2" strokeWidth="2.5" />
          <circle cx="56" cy="50" r="3.5" fill="#ffffff" opacity="0.85" />
          {/* WILD Banner */}
          <rect x="14" y="84" width="92" height="24" rx="8" fill="url(#wildGold)" stroke="#3d2203" strokeWidth="2" />
          <text x="60" y="101" textAnchor="middle" fill="#231202" fontFamily="Cinzel, serif" fontWeight="900" fontSize="16" letterSpacing="2">
            WILD
          </text>
        </svg>
      );

    case 'SCATTER':
      return (
        <svg viewBox="0 0 120 120" className={className} aria-label="SCATTER Ancient Temple Portal">
          <defs>
            <radialGradient id="scatPortal" cx="50%" cy="50%" r="52%">
              <stop offset="0%" stopColor="#a7f3d0" />
              <stop offset="35%" stopColor="#10b981" />
              <stop offset="70%" stopColor="#6d28d9" />
              <stop offset="100%" stopColor="#1e1b4b" />
            </radialGradient>
            <linearGradient id="scatStone" x1="0%" y1="0%" x2="0%" y2="100%">
              <stop offset="0%" stopColor="#5eead4" />
              <stop offset="15%" stopColor="#334155" />
              <stop offset="100%" stopColor="#0f172a" />
            </linearGradient>
            <linearGradient id="scatBanner" x1="0%" y1="0%" x2="100%" y2="0%">
              <stop offset="0%" stopColor="#047857" />
              <stop offset="50%" stopColor="#10b981" />
              <stop offset="100%" stopColor="#047857" />
            </linearGradient>
          </defs>
          <rect x="6" y="6" width="108" height="108" rx="18" fill="#09131e" stroke="#34d399" strokeWidth="3.5" />
          {/* Stepped Temple Pillars */}
          <path d="M22,86 L22,36 L34,22 L86,22 L98,36 L98,86 Z" fill="url(#scatStone)" stroke="#94a3b8" strokeWidth="2" />
          <rect x="28" y="15" width="64" height="10" rx="3" fill="#475569" stroke="#6ee7b7" strokeWidth="1.5" />
          {/* Swirling Portal Arch */}
          <path d="M36,84 L36,46 C36,30 84,30 84,46 L84,84 Z" fill="url(#scatPortal)" stroke="#a7f3d0" strokeWidth="2.5" />
          <ellipse cx="60" cy="56" rx="15" ry="20" fill="none" stroke="#ecfdf5" strokeWidth="2" strokeDasharray="6 4" opacity="0.85" />
          <circle cx="60" cy="55" r="7" fill="#ecfdf5" opacity="0.92" />
          {/* SCATTER Ribbon */}
          <rect x="10" y="84" width="100" height="24" rx="8" fill="url(#scatBanner)" stroke="#a7f3d0" strokeWidth="2" />
          <text x="60" y="100" textAnchor="middle" fill="#ffffff" fontFamily="Cinzel, serif" fontWeight="900" fontSize="13.5" letterSpacing="1.6">
            SCATTER
          </text>
        </svg>
      );

    case 'EXPLORER':
      return (
        <svg viewBox="0 0 120 120" className={className} aria-label="Relic Explorer">
          <defs>
            <radialGradient id="expBg" cx="50%" cy="40%" r="60%">
              <stop offset="0%" stopColor="#991b1b" />
              <stop offset="70%" stopColor="#450a0a" />
              <stop offset="100%" stopColor="#1c0606" />
            </radialGradient>
            <linearGradient id="expGold" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#fef08a" />
              <stop offset="50%" stopColor="#eab308" />
              <stop offset="100%" stopColor="#854d0e" />
            </linearGradient>
            <linearGradient id="hatBrown" x1="0%" y1="0%" x2="0%" y2="100%">
              <stop offset="0%" stopColor="#b45309" />
              <stop offset="100%" stopColor="#451a03" />
            </linearGradient>
          </defs>
          <rect x="8" y="8" width="104" height="104" rx="18" fill="url(#expBg)" stroke="url(#expGold)" strokeWidth="3.5" />
          {/* Golden Halo */}
          <circle cx="60" cy="58" r="36" fill="none" stroke="#fbbf24" strokeWidth="1.5" opacity="0.45" />
          {/* Explorer Fedora Hat */}
          <path d="M22,52 Q60,64 98,52 Q86,44 78,44 L72,26 Q60,21 48,26 L42,44 Q34,44 22,52 Z" fill="url(#hatBrown)" stroke="#fbbf24" strokeWidth="2" />
          <path d="M42,43 Q60,49 78,43 L76,38 Q60,44 44,38 Z" fill="#dc2626" />
          {/* Mysterious Silhouette Face & Scarf */}
          <path d="M40,56 Q60,63 80,56 L77,74 Q60,86 43,74 Z" fill="#f3c69f" stroke="#5c3317" strokeWidth="1.8" />
          <path d="M40,56 Q60,62 80,56 L78,63 Q60,67 42,63 Z" fill="#2d1709" opacity="0.65" />
          {/* Bright Eyes */}
          <circle cx="51" cy="66" r="2.6" fill="#1e1b4b" />
          <circle cx="69" cy="66" r="2.6" fill="#1e1b4b" />
          {/* Adventurer Collar + Glowing Lantern */}
          <path d="M28,100 C32,82 44,78 60,78 C76,78 88,82 92,100 Z" fill="#78350f" stroke="#f59e0b" strokeWidth="2" />
          <polygon points="50,78 60,94 70,78" fill="#fef3c7" />
          <circle cx="88" cy="76" r="10" fill="#fde047" opacity="0.88" />
          <circle cx="88" cy="76" r="5" fill="#ffffff" />
        </svg>
      );

    case 'IDOL':
      return (
        <svg viewBox="0 0 120 120" className={className} aria-label="Lost Golden Idol">
          <defs>
            <radialGradient id="idolBg" cx="50%" cy="45%" r="58%">
              <stop offset="0%" stopColor="#14532d" />
              <stop offset="75%" stopColor="#052e16" />
              <stop offset="100%" stopColor="#021309" />
            </radialGradient>
            <linearGradient id="idolGold" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#fff3b0" />
              <stop offset="48%" stopColor="#f59e0b" />
              <stop offset="100%" stopColor="#78350f" />
            </linearGradient>
          </defs>
          <rect x="8" y="8" width="104" height="104" rx="18" fill="url(#idolBg)" stroke="url(#idolGold)" strokeWidth="3.5" />
          {/* Feathered Sun Crown */}
          <path d="M24,42 L34,20 L48,30 L60,14 L72,30 L86,20 L96,42 Z" fill="url(#idolGold)" stroke="#451a03" strokeWidth="2" />
          {/* Carved Golden Mask */}
          <path d="M32,40 L88,40 L84,84 L60,100 L36,84 Z" fill="url(#idolGold)" stroke="#451a03" strokeWidth="2.5" />
          <rect x="44" y="46" width="32" height="6" rx="2" fill="#78350f" />
          {/* Glowing Emerald Eyes */}
          <polygon points="41,62 54,58 52,69 42,68" fill="#34d399" stroke="#064e3b" strokeWidth="1.5" />
          <polygon points="79,62 66,58 68,69 78,68" fill="#34d399" stroke="#064e3b" strokeWidth="1.5" />
          <circle cx="47" cy="63" r="2" fill="#ecfdf5" />
          <circle cx="73" cy="63" r="2" fill="#ecfdf5" />
          {/* Tribal Nose & Mouth */}
          <polygon points="60,60 55,74 65,74" fill="#b45309" />
          <rect x="44" y="80" width="32" height="8" rx="3" fill="#451a03" />
          <line x1="52" y1="80" x2="52" y2="88" stroke="#fde68a" strokeWidth="2" />
          <line x1="60" y1="80" x2="60" y2="88" stroke="#fde68a" strokeWidth="2" />
          <line x1="68" y1="80" x2="68" y2="88" stroke="#fde68a" strokeWidth="2" />
        </svg>
      );

    case 'CHEST':
      return (
        <svg viewBox="0 0 120 120" className={className} aria-label="Sunken Treasure Chest">
          <defs>
            <radialGradient id="chestBg" cx="50%" cy="40%" r="60%">
              <stop offset="0%" stopColor="#1e3a5f" />
              <stop offset="70%" stopColor="#0c1c31" />
              <stop offset="100%" stopColor="#050b14" />
            </radialGradient>
            <linearGradient id="woodGrad" x1="0%" y1="0%" x2="0%" y2="100%">
              <stop offset="0%" stopColor="#92400e" />
              <stop offset="100%" stopColor="#451a03" />
            </linearGradient>
            <linearGradient id="coinGold" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#fef9c3" />
              <stop offset="50%" stopColor="#facc15" />
              <stop offset="100%" stopColor="#b45309" />
            </linearGradient>
          </defs>
          <rect x="8" y="8" width="104" height="104" rx="18" fill="url(#chestBg)" stroke="#eab308" strokeWidth="3" />
          {/* Radiant Treasure Glow */}
          <ellipse cx="60" cy="54" rx="36" ry="20" fill="#fde047" opacity="0.32" />
          {/* Open Lid */}
          <path d="M24,48 C26,24 94,24 96,48 Z" fill="url(#woodGrad)" stroke="#f59e0b" strokeWidth="3" />
          {/* Overflowing Gold Coins & Gems */}
          <circle cx="42" cy="52" r="8" fill="url(#coinGold)" stroke="#78350f" strokeWidth="1.5" />
          <circle cx="56" cy="48" r="9" fill="url(#coinGold)" stroke="#78350f" strokeWidth="1.5" />
          <circle cx="71" cy="50" r="8.5" fill="url(#coinGold)" stroke="#78350f" strokeWidth="1.5" />
          <circle cx="81" cy="54" r="7" fill="url(#coinGold)" stroke="#78350f" strokeWidth="1.5" />
          <polygon points="50,42 56,34 62,42 56,50" fill="#ef4444" stroke="#fecaca" strokeWidth="1" />
          <polygon points="68,40 73,33 78,40 73,47" fill="#10b981" stroke="#a7f3d0" strokeWidth="1" />
          {/* Chest Base */}
          <rect x="22" y="54" width="76" height="44" rx="7" fill="url(#woodGrad)" stroke="#f59e0b" strokeWidth="3" />
          <line x1="22" y1="74" x2="98" y2="74" stroke="#f59e0b" strokeWidth="3" />
          <rect x="52" y="64" width="16" height="18" rx="4" fill="url(#coinGold)" stroke="#451a03" strokeWidth="2" />
          <circle cx="60" cy="72" r="2.8" fill="#451a03" />
        </svg>
      );

    case 'AMULET':
      return (
        <svg viewBox="0 0 120 120" className={className} aria-label="Sun Scarab Amulet">
          <defs>
            <radialGradient id="amuBg" cx="50%" cy="45%" r="58%">
              <stop offset="0%" stopColor="#164e63" />
              <stop offset="72%" stopColor="#082f49" />
              <stop offset="100%" stopColor="#041524" />
            </radialGradient>
            <radialGradient id="scarabGem" cx="40%" cy="35%" r="60%">
              <stop offset="0%" stopColor="#67e8f9" />
              <stop offset="55%" stopColor="#06b6d4" />
              <stop offset="100%" stopColor="#155e75" />
            </radialGradient>
          </defs>
          <rect x="8" y="8" width="104" height="104" rx="18" fill="url(#amuBg)" stroke="#38bdf8" strokeWidth="3" />
          {/* Golden Wings */}
          <path d="M60,54 L16,38 L22,56 L18,68 L48,66 Z" fill="#f59e0b" stroke="#fef08a" strokeWidth="1.5" />
          <path d="M60,54 L104,38 L98,56 L102,68 L72,66 Z" fill="#f59e0b" stroke="#fef08a" strokeWidth="1.5" />
          {/* Sun Orb Top */}
          <circle cx="60" cy="28" r="10" fill="#fde047" stroke="#b45309" strokeWidth="2" />
          {/* Turquoise Scarab Body */}
          <ellipse cx="60" cy="64" rx="20" ry="26" fill="url(#scarabGem)" stroke="#fef08a" strokeWidth="3" />
          <line x1="60" y1="48" x2="60" y2="88" stroke="#083344" strokeWidth="2.5" />
          <path d="M43,54 Q60,46 77,54" fill="none" stroke="#fef08a" strokeWidth="2.5" />
          <circle cx="53" cy="60" r="3" fill="#ecfeff" opacity="0.7" />
        </svg>
      );

    case 'ACE':
      return <RuneCardSymbol letter="A" primary="#ef4444" secondary="#7f1d1d" border="#f59e0b" className={className} />;
    case 'KING':
      return <RuneCardSymbol letter="K" primary="#a855f7" secondary="#4c1d95" border="#e5b34b" className={className} />;
    case 'QUEEN':
      return <RuneCardSymbol letter="Q" primary="#10b981" secondary="#064e3b" border="#e5b34b" className={className} />;
    case 'JACK':
      return <RuneCardSymbol letter="J" primary="#3b82f6" secondary="#1e3a8a" border="#e5b34b" className={className} />;
  }
});

SymbolArt.displayName = 'SymbolArt';

interface RuneCardSymbolProps {
  letter: string;
  primary: string;
  secondary: string;
  border: string;
  className: string;
}

const RuneCardSymbol: React.FC<RuneCardSymbolProps> = ({ letter, primary, secondary, border, className }) => {
  const gradId = `runeGrad-${letter}`;
  const textGradId = `runeText-${letter}`;
  return (
    <svg viewBox="0 0 120 120" className={className} aria-label={`Stone Rune ${letter}`}>
      <defs>
        <radialGradient id={gradId} cx="50%" cy="38%" r="62%">
          <stop offset="0%" stopColor={primary} stopOpacity="0.45" />
          <stop offset="65%" stopColor={secondary} stopOpacity="0.82" />
          <stop offset="100%" stopColor="#091117" />
        </radialGradient>
        <linearGradient id={textGradId} x1="0%" y1="0%" x2="0%" y2="100%">
          <stop offset="0%" stopColor="#fff9db" />
          <stop offset="45%" stopColor={primary} />
          <stop offset="100%" stopColor="#ffe082" />
        </linearGradient>
      </defs>
      {/* Carved Octagonal Stone Slab */}
      <polygon
        points="24,10 96,10 110,24 110,96 96,110 24,110 10,96 10,24"
        fill={`url(#${gradId})`}
        stroke={border}
        strokeWidth="3"
      />
      <polygon
        points="28,17 92,17 103,28 103,92 92,103 28,103 17,92 17,28"
        fill="none"
        stroke={primary}
        strokeWidth="1.2"
        opacity="0.55"
      />
      {/* Corner Gems */}
      <circle cx="24" cy="24" r="3" fill={border} />
      <circle cx="96" cy="24" r="3" fill={border} />
      <circle cx="24" cy="96" r="3" fill={border} />
      <circle cx="96" cy="96" r="3" fill={border} />
      {/* Chiseled Letter */}
      <text
        x="60"
        y="80"
        textAnchor="middle"
        fill={`url(#${textGradId})`}
        stroke="#1c0f04"
        strokeWidth="3"
        paintOrder="stroke"
        fontFamily="Cinzel Decorative, Cinzel, serif"
        fontWeight="900"
        fontSize="62"
      >
        {letter}
      </text>
    </svg>
  );
};
