const LEGACY_PLACEHOLDER = 'https://images.unsplash.com/photo-1522335789203-aabd1fc54bc9?q=80&w=1200&auto=format&fit=crop';

const FALLBACK_IMAGES = [
  'https://images.unsplash.com/photo-1523275335684-37898b6baf30?q=80&w=1200&auto=format&fit=crop',
  'https://images.unsplash.com/photo-1542291026-7eec264c27ff?q=80&w=1200&auto=format&fit=crop',
  'https://images.unsplash.com/photo-1515562141207-7a88fb7ce338?q=80&w=1200&auto=format&fit=crop',
  'https://images.unsplash.com/photo-1503602642458-232111445657?q=80&w=1200&auto=format&fit=crop',
  'https://images.unsplash.com/photo-1509042239860-f550ce710b93?q=80&w=1200&auto=format&fit=crop',
  'https://images.unsplash.com/photo-1491553895911-0055eca6402d?q=80&w=1200&auto=format&fit=crop'
];

/**
 * Returns a stable, varied fallback per lot. Stability prevents a card image
 * from changing during polling, while different auction IDs avoid repetition.
 */
export function getLotImage(lot) {
  if (lot?.imageUrl && lot.imageUrl !== LEGACY_PLACEHOLDER) {
    return lot.imageUrl;
  }

  const id = Number(lot?.auctionId) || 0;
  return FALLBACK_IMAGES[Math.abs(id) % FALLBACK_IMAGES.length];
}
