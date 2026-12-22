-- AksesSetara Row Level Security (RLS), Grants & Secure RPC Function
-- Run after schema.sql

ALTER TABLE public.users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.facility_categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.facilities ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.accessibility_features ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.facility_accessibility ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_bookmarks ENABLE ROW LEVEL SECURITY;

-- Explicit Data API table & sequence grants (protected by RLS policies below)
GRANT USAGE ON SCHEMA public TO anon, authenticated;
GRANT SELECT ON public.facility_categories, public.accessibility_features, public.facilities, public.facility_accessibility TO anon, authenticated;
GRANT INSERT, UPDATE, DELETE ON public.facility_categories, public.accessibility_features, public.facilities, public.facility_accessibility TO authenticated;
GRANT SELECT, INSERT, UPDATE ON public.users TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.user_bookmarks TO authenticated;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO authenticated;

-- Non-exposed schema for internal SECURITY DEFINER helpers (never callable as public RPC)
CREATE SCHEMA IF NOT EXISTS private;
REVOKE ALL ON SCHEMA private FROM PUBLIC;
GRANT USAGE ON SCHEMA private TO authenticated, anon;

CREATE OR REPLACE FUNCTION private.is_admin()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT EXISTS (
    SELECT 1 FROM public.users
    WHERE user_id = (SELECT auth.uid()) AND role = 'ADMIN' AND is_active = TRUE
  );
$$;

CREATE OR REPLACE FUNCTION private.current_user_role()
RETURNS TEXT
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT role FROM public.users WHERE user_id = (SELECT auth.uid());
$$;

REVOKE ALL ON FUNCTION private.is_admin() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION private.is_admin() TO anon, authenticated;
REVOKE ALL ON FUNCTION private.current_user_role() FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION private.current_user_role() TO authenticated;

-- 1. users policies (member can only read/update self, cannot elevate role)
DROP POLICY IF EXISTS "users_select_self_or_admin" ON public.users;
CREATE POLICY "users_select_self_or_admin" ON public.users
  FOR SELECT TO authenticated
  USING ((SELECT auth.uid()) = user_id OR private.is_admin());

DROP POLICY IF EXISTS "users_insert_self_member" ON public.users;
CREATE POLICY "users_insert_self_member" ON public.users
  FOR INSERT TO authenticated
  WITH CHECK ((SELECT auth.uid()) = user_id AND role = 'MEMBER');

DROP POLICY IF EXISTS "users_update_self_no_role_change" ON public.users;
CREATE POLICY "users_update_self_no_role_change" ON public.users
  FOR UPDATE TO authenticated
  USING ((SELECT auth.uid()) = user_id)
  WITH CHECK ((SELECT auth.uid()) = user_id AND role = private.current_user_role());

-- 2. facility_categories & accessibility_features (public read, admin write)
DROP POLICY IF EXISTS "categories_public_read" ON public.facility_categories;
DROP POLICY IF EXISTS "categories_admin_insert" ON public.facility_categories;
DROP POLICY IF EXISTS "categories_admin_update" ON public.facility_categories;
DROP POLICY IF EXISTS "categories_admin_delete" ON public.facility_categories;
CREATE POLICY "categories_public_read" ON public.facility_categories
  FOR SELECT TO anon, authenticated USING (TRUE);
CREATE POLICY "categories_admin_insert" ON public.facility_categories
  FOR INSERT TO authenticated WITH CHECK (private.is_admin());
CREATE POLICY "categories_admin_update" ON public.facility_categories
  FOR UPDATE TO authenticated USING (private.is_admin()) WITH CHECK (private.is_admin());
CREATE POLICY "categories_admin_delete" ON public.facility_categories
  FOR DELETE TO authenticated USING (private.is_admin());

DROP POLICY IF EXISTS "features_public_read" ON public.accessibility_features;
DROP POLICY IF EXISTS "features_admin_insert" ON public.accessibility_features;
DROP POLICY IF EXISTS "features_admin_update" ON public.accessibility_features;
DROP POLICY IF EXISTS "features_admin_delete" ON public.accessibility_features;
CREATE POLICY "features_public_read" ON public.accessibility_features
  FOR SELECT TO anon, authenticated USING (TRUE);
CREATE POLICY "features_admin_insert" ON public.accessibility_features
  FOR INSERT TO authenticated WITH CHECK (private.is_admin());
CREATE POLICY "features_admin_update" ON public.accessibility_features
  FOR UPDATE TO authenticated USING (private.is_admin()) WITH CHECK (private.is_admin());
CREATE POLICY "features_admin_delete" ON public.accessibility_features
  FOR DELETE TO authenticated USING (private.is_admin());

-- 3. facilities & facility_accessibility (non-archived public read, admin full CRUD)
DROP POLICY IF EXISTS "facilities_read_published_or_admin" ON public.facilities;
DROP POLICY IF EXISTS "facilities_admin_insert" ON public.facilities;
DROP POLICY IF EXISTS "facilities_admin_update" ON public.facilities;
DROP POLICY IF EXISTS "facilities_admin_delete" ON public.facilities;
CREATE POLICY "facilities_read_published_or_admin" ON public.facilities
  FOR SELECT TO anon, authenticated
  USING (publication_status IN ('PUBLISHED', 'PENDING') OR private.is_admin());
CREATE POLICY "facilities_admin_insert" ON public.facilities
  FOR INSERT TO authenticated WITH CHECK (private.is_admin());
CREATE POLICY "facilities_admin_update" ON public.facilities
  FOR UPDATE TO authenticated USING (private.is_admin()) WITH CHECK (private.is_admin());
CREATE POLICY "facilities_admin_delete" ON public.facilities
  FOR DELETE TO authenticated USING (private.is_admin());

DROP POLICY IF EXISTS "facility_access_read" ON public.facility_accessibility;
DROP POLICY IF EXISTS "facility_access_admin_insert" ON public.facility_accessibility;
DROP POLICY IF EXISTS "facility_access_admin_update" ON public.facility_accessibility;
DROP POLICY IF EXISTS "facility_access_admin_delete" ON public.facility_accessibility;
CREATE POLICY "facility_access_read" ON public.facility_accessibility
  FOR SELECT TO anon, authenticated
  USING (
    EXISTS (
      SELECT 1 FROM public.facilities f
      WHERE f.facility_id = facility_accessibility.facility_id
        AND (f.publication_status IN ('PUBLISHED', 'PENDING') OR private.is_admin())
    )
  );
CREATE POLICY "facility_access_admin_insert" ON public.facility_accessibility
  FOR INSERT TO authenticated WITH CHECK (private.is_admin());
CREATE POLICY "facility_access_admin_update" ON public.facility_accessibility
  FOR UPDATE TO authenticated USING (private.is_admin()) WITH CHECK (private.is_admin());
CREATE POLICY "facility_access_admin_delete" ON public.facility_accessibility
  FOR DELETE TO authenticated USING (private.is_admin());

-- 4. user_bookmarks (strictly isolated per authenticated user)
DROP POLICY IF EXISTS "Users can view own bookmarks" ON public.user_bookmarks;
DROP POLICY IF EXISTS "Users can insert own bookmarks" ON public.user_bookmarks;
DROP POLICY IF EXISTS "Users can update own bookmarks" ON public.user_bookmarks;
DROP POLICY IF EXISTS "Users can delete own bookmarks" ON public.user_bookmarks;
CREATE POLICY "Users can view own bookmarks" ON public.user_bookmarks
  FOR SELECT TO authenticated
  USING ((SELECT auth.uid()) = user_id);
CREATE POLICY "Users can insert own bookmarks" ON public.user_bookmarks
  FOR INSERT TO authenticated
  WITH CHECK ((SELECT auth.uid()) = user_id);
CREATE POLICY "Users can update own bookmarks" ON public.user_bookmarks
  FOR UPDATE TO authenticated
  USING ((SELECT auth.uid()) = user_id)
  WITH CHECK ((SELECT auth.uid()) = user_id);
CREATE POLICY "Users can delete own bookmarks" ON public.user_bookmarks
  FOR DELETE TO authenticated
  USING ((SELECT auth.uid()) = user_id);

-- 5. Privacy-by-Design RPC for disability presence map pins (~110m fuzzing, hourly rotating hash, 6h auto-expiry)
CREATE OR REPLACE FUNCTION public.get_public_presence_points()
RETURNS TABLE (
    presence_id_hash TEXT,
    accessibility_preference TEXT,
    presence_lat DOUBLE PRECISION,
    presence_lng DOUBLE PRECISION,
    assistance_status TEXT,
    updated_at TIMESTAMPTZ
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT
    md5(u.user_id::text || date_trunc('hour', NOW())::text) AS presence_id_hash,
    u.accessibility_preference,
    ROUND(u.presence_lat::numeric, 3)::double precision AS presence_lat,
    ROUND(u.presence_lng::numeric, 3)::double precision AS presence_lng,
    u.assistance_status,
    u.updated_at
  FROM public.users u
  WHERE u.share_presence = TRUE
    AND u.is_active = TRUE
    AND u.presence_lat IS NOT NULL
    AND u.presence_lng IS NOT NULL
    AND u.updated_at >= NOW() - INTERVAL '6 hours';
$$;

-- Explicit RPC execute privileges
REVOKE ALL ON FUNCTION public.get_public_presence_points() FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.get_public_presence_points() TO authenticated;
