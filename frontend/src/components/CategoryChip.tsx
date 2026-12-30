export function CategoryChip({ name, color }: { name: string; color?: string }) {
  const safeColor = color || '#0E7490';
  return (
    <span
      className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium border"
      style={{
        backgroundColor: `${safeColor}14`,
        borderColor: `${safeColor}33`,
        color: '#0F172A',
      }}
    >
      <span className="w-2 h-2 rounded-full shrink-0" style={{ backgroundColor: safeColor }} />
      {name}
    </span>
  );
}
