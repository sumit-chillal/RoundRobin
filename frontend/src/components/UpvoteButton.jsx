import React from 'react';
import { motion } from 'framer-motion';
import { ChevronUp } from 'lucide-react';

export default function UpvoteButton({ count = 0, voted = false, disabled = false, onClick, size = 'md' }) {
  const sizeCls =
    size === 'lg'
      ? 'h-16 w-14 rounded-2xl text-sm'
      : size === 'sm'
        ? 'h-11 w-10 rounded-xl text-[10px]'
        : 'h-14 w-12 rounded-xl text-xs';

  return (
    <motion.button
      type="button"
      disabled={disabled}
      onClick={onClick}
      aria-pressed={voted}
      aria-label={voted ? `Remove vote (${count})` : `Upvote (${count})`}
      animate={voted ? { scale: [1, 1.12, 1] } : { scale: 1 }}
      transition={{ duration: 0.28, ease: 'easeOut' }}
      whileTap={{ scale: 0.94 }}
      className={`flex shrink-0 flex-col items-center justify-center border font-mono font-bold transition-colors disabled:opacity-60 ${sizeCls} ${
        voted
          ? 'bg-[#00BFA6] text-white border-[#00BFA6] shadow-[0_4px_14px_rgba(0,191,166,0.35)]'
          : 'bg-white/80 text-slate-700 border-slate-200 hover:border-[#00BFA6] hover:text-[#00BFA6]'
      }`}
    >
      {voted ? (
        <svg className={size === 'lg' ? 'h-4 w-4 mb-0.5' : 'h-3.5 w-3.5 mb-0.5'} viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
          <path d="M12 5l8 12H4z" />
        </svg>
      ) : (
        <ChevronUp className={size === 'lg' ? 'h-5 w-5' : 'h-4 w-4'} />
      )}
      <span>{count}</span>
    </motion.button>
  );
}
