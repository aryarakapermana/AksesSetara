-- AksesSetara PostgreSQL Schema (7 Core Tables)
-- Run in Supabase SQL Editor

CREATE TABLE IF NOT EXISTS public.users (
    user_id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name TEXT NOT NULL,
    email TEXT UNIQUE NOT NULL,
    role TEXT NOT NULL DEFAULT 'MEMBER' CHECK (role IN ('ADMIN', 'MEMBER')),
    accessibility_preference TEXT NOT NULL DEFAULT 'WHEELCHAIR'
        CHECK (accessibility_preference IN ('WHEELCHAIR', 'LOW_VISION', 'HEARING', 'COMPANION')),
    share_presence BOOLEAN NOT NULL DEFAULT FALSE,
    presence_lat DOUBLE PRECISION,
    presence_lng DOUBLE PRECISION,
    assistance_status TEXT NOT NULL DEFAULT 'NONE'
        CHECK (assistance_status IN ('NONE', 'NEEDS_ASSISTANCE', 'ASSISTED')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.facility_categories (
    category_id BIGSERIAL PRIMARY KEY,
    category_name TEXT UNIQUE NOT NULL,
    description TEXT
);

CREATE TABLE IF NOT EXISTS public.facilities (
    facility_id BIGSERIAL PRIMARY KEY,
    category_id BIGINT NOT NULL REFERENCES public.facility_categories(category_id) ON DELETE RESTRICT,
    created_by UUID REFERENCES public.users(user_id) ON DELETE SET NULL,
    facility_name TEXT NOT NULL,
    address TEXT NOT NULL,
    city TEXT NOT NULL,
    description TEXT,
    phone TEXT,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    publication_status TEXT NOT NULL DEFAULT 'PENDING'
        CHECK (publication_status IN ('PENDING', 'PUBLISHED', 'ARCHIVED')),
    data_confidence TEXT NOT NULL DEFAULT 'NO_DATA'
        CHECK (data_confidence IN ('VERIFIED', 'PARTIAL', 'NO_DATA')),
    coordinate_accuracy TEXT NOT NULL DEFAULT 'EXACT'
        CHECK (coordinate_accuracy IN ('EXACT', 'APPROX_CITY')),
    last_verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_facilities_city ON public.facilities(city);
CREATE INDEX IF NOT EXISTS idx_facilities_status ON public.facilities(publication_status);
CREATE INDEX IF NOT EXISTS idx_facilities_category ON public.facilities(category_id);
CREATE INDEX IF NOT EXISTS idx_facilities_created_by ON public.facilities(created_by);

CREATE TABLE IF NOT EXISTS public.accessibility_features (
    feature_id BIGSERIAL PRIMARY KEY,
    feature_code TEXT UNIQUE NOT NULL,
    feature_name TEXT NOT NULL,
    description TEXT
);

CREATE TABLE IF NOT EXISTS public.facility_accessibility (
    facility_id BIGINT NOT NULL REFERENCES public.facilities(facility_id) ON DELETE CASCADE,
    feature_id BIGINT NOT NULL REFERENCES public.accessibility_features(feature_id) ON DELETE CASCADE,
    availability TEXT NOT NULL DEFAULT 'UNKNOWN'
        CHECK (availability IN ('AVAILABLE', 'UNAVAILABLE', 'UNKNOWN')),
    notes TEXT,
    PRIMARY KEY (facility_id, feature_id)
);

CREATE INDEX IF NOT EXISTS idx_facility_accessibility_feature ON public.facility_accessibility(feature_id);

-- Admin-only field audit and verification reports
CREATE TABLE IF NOT EXISTS public.reports (
    report_id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES public.users(user_id) ON DELETE CASCADE,
    facility_id BIGINT NOT NULL REFERENCES public.facilities(facility_id) ON DELETE CASCADE,
    report_type TEXT NOT NULL,
    description TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'SUBMITTED'
        CHECK (status IN ('SUBMITTED', 'IN_REVIEW', 'RESOLVED', 'REJECTED')),
    admin_note TEXT,
    reviewed_by UUID REFERENCES public.users(user_id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_reports_status ON public.reports(status);
CREATE INDEX IF NOT EXISTS idx_reports_facility ON public.reports(facility_id);
CREATE INDEX IF NOT EXISTS idx_reports_user_id ON public.reports(user_id);
CREATE INDEX IF NOT EXISTS idx_reports_reviewed_by ON public.reports(reviewed_by);

CREATE TABLE IF NOT EXISTS public.report_status_history (
    history_id BIGSERIAL PRIMARY KEY,
    report_id BIGINT NOT NULL REFERENCES public.reports(report_id) ON DELETE CASCADE,
    changed_by UUID NOT NULL REFERENCES public.users(user_id) ON DELETE CASCADE,
    old_status TEXT,
    new_status TEXT NOT NULL CHECK (new_status IN ('SUBMITTED', 'IN_REVIEW', 'RESOLVED', 'REJECTED')),
    note TEXT,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_report_history_report_id ON public.report_status_history(report_id);
CREATE INDEX IF NOT EXISTS idx_report_history_changed_by ON public.report_status_history(changed_by);
