
BEGIN;

ALTER TABLE public.fashion_wishlist
    ALTER COLUMN estimated_price DROP NOT NULL,
    ALTER COLUMN estimated_price DROP DEFAULT;

COMMIT;