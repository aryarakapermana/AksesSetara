-- AksesSetara Row Level Security (RLS) & Secure RPC Functions
-- Run after schema.sql

ALTER TABLE public.users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.facility_categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.facilities ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.accessibility_features ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.facility_accessibility ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.report_status_history ENABLE ROW LEVEL SECURITY;

-- Helper: verify ADMIN role without client-side spoofing
CREATE OR REPLACE FUNCTION public.is_admin()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT EXISTS (
    SELECT 1 FROM public.users
    WHERE user_id = auth.uid() AND role = 'ADMIN' AND is_active = TRUE
  );
$$;

-- Helper: read current user role safely without triggering RLS recursion
CREATE OR REPLACE FUNCTION public.current_user_role()
RETURNS TEXT
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT role FROM public.users WHERE user_id = auth.uid();
$$;

-- 1. users policies (member can only read/update self, cannot elevate role)
DROP POLICY IF EXISTS "users_select_self_or_admin" ON public.users;
CREATE POLICY "users_select_self_or_admin" ON public.users
  FOR SELECT USING (auth.uid() = user_id OR public.is_admin());

DROP POLICY IF EXISTS "users_insert_self_member" ON public.users;
CREATE POLICY "users_insert_self_member" ON public.users
  FOR INSERT WITH CHECK (auth.uid() = user_id AND role = 'MEMBER');

DROP POLICY IF EXISTS "users_update_self_no_role_change" ON public.users;
CREATE POLICY "users_update_self_no_role_change" ON public.users
  FOR UPDATE USING (auth.uid() = user_id)
  WITH CHECK (
    auth.uid() = user_id
    AND role = public.current_user_role()
  );

-- 2. facility_categories & accessibility_features (public read, admin write)
DROP POLICY IF EXISTS "categories_public_read" ON public.facility_categories;
CREATE POLICY "categories_public_read" ON public.facility_categories
  FOR SELECT USING (TRUE);
DROP POLICY IF EXISTS "categories_admin_write" ON public.facility_categories;
CREATE POLICY "categories_admin_write" ON public.facility_categories
  FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

DROP POLICY IF EXISTS "features_public_read" ON public.accessibility_features;
CREATE POLICY "features_public_read" ON public.accessibility_features
  FOR SELECT USING (TRUE);
DROP POLICY IF EXISTS "features_admin_write" ON public.accessibility_features;
CREATE POLICY "features_admin_write" ON public.accessibility_features
  FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

-- 3. facilities & facility_accessibility (published public read, admin full CRUD)
DROP POLICY IF EXISTS "facilities_read_published_or_admin" ON public.facilities;
CREATE POLICY "facilities_read_published_or_admin" ON public.facilities
  FOR SELECT USING (publication_status = 'PUBLISHED' OR public.is_admin());
DROP POLICY IF EXISTS "facilities_admin_write" ON public.facilities;
CREATE POLICY "facilities_admin_write" ON public.facilities
  FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

DROP POLICY IF EXISTS "facility_access_read" ON public.facility_accessibility;
CREATE POLICY "facility_access_read" ON public.facility_accessibility
  FOR SELECT USING (
    EXISTS (
      SELECT 1 FROM public.facilities f
      WHERE f.facility_id = facility_accessibility.facility_id
        AND (f.publication_status = 'PUBLISHED' OR public.is_admin())
    )
  );
DROP POLICY IF EXISTS "facility_access_admin_write" ON public.facility_accessibility;
CREATE POLICY "facility_access_admin_write" ON public.facility_accessibility
  FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

-- 4. reports & report_status_history (exclusively ADMIN)
DROP POLICY IF EXISTS "reports_admin_only" ON public.reports;
CREATE POLICY "reports_admin_only" ON public.reports
  FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

DROP POLICY IF EXISTS "report_history_admin_only" ON public.report_status_history;
CREATE POLICY "report_history_admin_only" ON public.report_status_history
  FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

-- 5. Privacy-by-Design RPC for disability presence map pins (omits name & email)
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
    md5(u.user_id::text) AS presence_id_hash,
    u.accessibility_preference,
    u.presence_lat,
    u.presence_lng,
    u.assistance_status,
    u.updated_at
  FROM public.users u
  WHERE u.share_presence = TRUE
    AND u.is_active = TRUE
    AND u.presence_lat IS NOT NULL
    AND u.presence_lng IS NOT NULL;
$$;

-- 6. Atomic Admin report status transition + optional facility publication
CREATE OR REPLACE FUNCTION public.update_admin_report_status(
    p_report_id BIGINT,
    p_new_status TEXT,
    p_note TEXT,
    p_publish_facility BOOLEAN DEFAULT FALSE
)
RETURNS public.reports
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_old_status TEXT;
  v_updated public.reports;
BEGIN
  IF NOT public.is_admin() THEN
    RAISE EXCEPTION 'Only ADMIN can update report status';
  END IF;

  SELECT status INTO v_old_status FROM public.reports WHERE report_id = p_report_id;
  IF NOT FOUND THEN
    RAISE EXCEPTION 'Report not found';
  END IF;

  UPDATE public.reports
  SET status = p_new_status,
      admin_note = p_note,
      reviewed_by = auth.uid(),
      updated_at = NOW()
  WHERE report_id = p_report_id
  RETURNING * INTO v_updated;

  INSERT INTO public.report_status_history (report_id, changed_by, old_status, new_status, note)
  VALUES (p_report_id, auth.uid(), v_old_status, p_new_status, p_note);

  IF p_publish_facility AND p_new_status = 'RESOLVED' THEN
    UPDATE public.facilities
    SET publication_status = 'PUBLISHED', updated_at = NOW()
    WHERE facility_id = v_updated.facility_id;
  END IF;

  RETURN v_updated;
END;
$$;

-- Explicit RPC execute privileges
GRANT EXECUTE ON FUNCTION public.get_public_presence_points() TO anon, authenticated;
REVOKE ALL ON FUNCTION public.update_admin_report_status(BIGINT, TEXT, TEXT, BOOLEAN) FROM anon;
GRANT EXECUTE ON FUNCTION public.update_admin_report_status(BIGINT, TEXT, TEXT, BOOLEAN) TO authenticated;
