import type { RatePoint } from '../types';

interface SparklineProps {
  points: RatePoint[];
}

export function Sparkline({ points }: SparklineProps) {
  if (points.length < 2) {
    return (
      <div className="sparkline-placeholder">
        {points.length === 0 ? 'No readings yet' : 'Collecting trend...'}
      </div>
    );
  }

  const width = 220;
  const height = 44;
  const padding = 4;

  const values = points.map((p) => Number(p.value));
  const min = Math.min(...values);
  const max = Math.max(...values);
  const range = max - min || 1;

  const coords = values.map((val, idx) => {
    const x = padding + (idx / (values.length - 1)) * (width - padding * 2);
    const y = height - padding - ((val - min) / range) * (height - padding * 2);
    return `${x.toFixed(1)},${y.toFixed(1)}`;
  });

  const trendingUp = values[values.length - 1] >= values[0];
  const strokeColor = trendingUp ? '#34d399' : '#f87171';

  return (
    <svg
      className="sparkline"
      viewBox={`0 0 ${width} ${height}`}
      preserveAspectRatio="none"
      aria-label="Recent rate trend"
    >
      <polyline
        fill="none"
        stroke={strokeColor}
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
        points={coords.join(' ')}
      />
    </svg>
  );
}
