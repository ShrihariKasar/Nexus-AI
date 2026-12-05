export function KnowledgeNetworkBackground() {
  return (
    <div
      className="pointer-events-none absolute inset-0 overflow-hidden select-none"
      aria-hidden="true"
    >
      {/* Ambient glowing orbs matching reference */}
      <div className="absolute -top-20 -right-16 h-72 w-72 rounded-full bg-[#3B82F6]/30 blur-[90px]" />
      <div className="absolute top-1/3 right-4 h-56 w-56 rounded-full bg-[#6738F5]/35 blur-[80px]" />
      <div className="absolute -bottom-24 -left-16 h-72 w-72 rounded-full bg-[#8B45FF]/45 blur-[95px]" />

      {/* Connected knowledge graph & emerging digital globe (reduced on small mobile) */}
      <svg
        viewBox="0 0 600 660"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        className="absolute inset-0 h-full w-full opacity-75 sm:opacity-95"
        preserveAspectRatio="xMaxYMax slice"
      >
        <defs>
          <radialGradient id="nexusGlobeGlow" cx="50%" cy="50%" r="50%">
            <stop offset="0%" stopColor="#60A5FA" stopOpacity="0.45" />
            <stop offset="55%" stopColor="#3B82F6" stopOpacity="0.22" />
            <stop offset="85%" stopColor="#6738F5" stopOpacity="0.12" />
            <stop offset="100%" stopColor="#07154D" stopOpacity="0" />
          </radialGradient>

          <radialGradient id="nexusNodeGlow" cx="50%" cy="50%" r="50%">
            <stop offset="0%" stopColor="#FFFFFF" stopOpacity="1" />
            <stop offset="40%" stopColor="#C4B5FD" stopOpacity="0.85" />
            <stop offset="100%" stopColor="#8B45FF" stopOpacity="0" />
          </radialGradient>

          <linearGradient id="nexusEdgeGrad" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#93C5FD" stopOpacity="0.45" />
            <stop offset="100%" stopColor="#A78BFA" stopOpacity="0.18" />
          </linearGradient>

          <clipPath id="globeClip">
            <circle cx="485" cy="565" r="205" />
          </clipPath>
        </defs>

        {/* Constellation Edges (upper & mid-right network) */}
        <g stroke="url(#nexusEdgeGrad)" strokeWidth="1.1">
          <line x1="340" y1="65" x2="455" y2="120" />
          <line x1="455" y1="120" x2="545" y2="75" />
          <line x1="455" y1="120" x2="495" y2="215" />
          <line x1="455" y1="120" x2="365" y2="195" />
          <line x1="365" y1="195" x2="290" y2="135" />
          <line x1="365" y1="195" x2="495" y2="215" />
          <line x1="365" y1="195" x2="345" y2="305" />
          <line x1="495" y1="215" x2="575" y2="265" />
          <line x1="495" y1="215" x2="440" y2="320" />
          <line x1="345" y1="305" x2="440" y2="320" />
          <line x1="345" y1="305" x2="275" y2="380" />
          <line x1="440" y1="320" x2="545" y2="355" />
          <line x1="440" y1="320" x2="420" y2="410" />
          <line x1="545" y1="355" x2="485" y2="420" />
        </g>

        {/* Luminous Digital Globe emerging from bottom-right */}
        <g>
          <circle cx="485" cy="565" r="245" fill="url(#nexusGlobeGlow)" />
          <circle
            cx="485"
            cy="565"
            r="205"
            fill="#0B1E6B"
            fillOpacity="0.45"
            stroke="#93C5FD"
            strokeOpacity="0.55"
            strokeWidth="1.5"
          />

          {/* Wireframe latitude/longitude arcs clipped to globe */}
          <g clipPath="url(#globeClip)" stroke="#93C5FD" strokeOpacity="0.28" strokeWidth="1">
            <ellipse cx="485" cy="565" rx="205" ry="68" transform="rotate(-18 485 565)" />
            <ellipse cx="485" cy="565" rx="205" ry="125" transform="rotate(-18 485 565)" />
            <ellipse cx="485" cy="565" rx="75" ry="205" transform="rotate(-18 485 565)" />
            <ellipse cx="485" cy="565" rx="145" ry="205" transform="rotate(-18 485 565)" />
            <line x1="280" y1="530" x2="680" y2="450" />
            <line x1="310" y1="620" x2="670" y2="540" />
            <line x1="365" y1="380" x2="575" y2="660" />
          </g>

          {/* Globe surface network nodes */}
          <g>
            <circle cx="395" cy="445" r="5" fill="#E0E7FF" className="nexus-auth-node" />
            <circle cx="465" cy="405" r="4" fill="#93C5FD" className="nexus-auth-node" style={{ animationDelay: '0.8s' }} />
            <circle cx="535" cy="440" r="5.5" fill="#FFFFFF" className="nexus-auth-node" style={{ animationDelay: '1.4s' }} />
            <circle cx="345" cy="510" r="4.5" fill="#C4B5FD" className="nexus-auth-node" style={{ animationDelay: '2.1s' }} />
            <circle cx="430" cy="515" r="6" fill="#FFFFFF" className="nexus-auth-node" style={{ animationDelay: '0.4s' }} />
            <circle cx="515" cy="525" r="4.5" fill="#93C5FD" className="nexus-auth-node" style={{ animationDelay: '1.7s' }} />
            <circle cx="380" cy="590" r="4" fill="#A78BFA" className="nexus-auth-node" style={{ animationDelay: '2.6s' }} />
            <circle cx="475" cy="605" r="5" fill="#E0E7FF" className="nexus-auth-node" style={{ animationDelay: '1.1s' }} />
          </g>
        </g>

        {/* Glowing Constellation Nodes */}
        <g>
          <circle cx="340" cy="65" r="10" fill="url(#nexusNodeGlow)" />
          <circle cx="340" cy="65" r="3" fill="#FFFFFF" />

          <circle cx="455" cy="120" r="14" fill="url(#nexusNodeGlow)" className="nexus-auth-node" />
          <circle cx="455" cy="120" r="4" fill="#FFFFFF" />

          <circle cx="545" cy="75" r="9" fill="url(#nexusNodeGlow)" />
          <circle cx="545" cy="75" r="2.5" fill="#E0E7FF" />

          <circle cx="365" cy="195" r="13" fill="url(#nexusNodeGlow)" className="nexus-auth-node" style={{ animationDelay: '1.2s' }} />
          <circle cx="365" cy="195" r="3.5" fill="#FFFFFF" />

          <circle cx="495" cy="215" r="16" fill="url(#nexusNodeGlow)" className="nexus-auth-node" style={{ animationDelay: '0.6s' }} />
          <circle cx="495" cy="215" r="4.5" fill="#FFFFFF" />

          <circle cx="345" cy="305" r="11" fill="url(#nexusNodeGlow)" className="nexus-auth-node" style={{ animationDelay: '1.8s' }} />
          <circle cx="345" cy="305" r="3" fill="#C4B5FD" />

          <circle cx="440" cy="320" r="14" fill="url(#nexusNodeGlow)" className="nexus-auth-node" style={{ animationDelay: '2.4s' }} />
          <circle cx="440" cy="320" r="4" fill="#FFFFFF" />

          <circle cx="290" cy="135" r="6" fill="#93C5FD" fillOpacity="0.65" />
          <circle cx="275" cy="380" r="5" fill="#C4B5FD" fillOpacity="0.55" />
          <circle cx="545" cy="355" r="8" fill="url(#nexusNodeGlow)" />
          <circle cx="545" cy="355" r="2.5" fill="#FFFFFF" />
        </g>
      </svg>
    </div>
  );
}
