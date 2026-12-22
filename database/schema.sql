-- AksesSetara PostgreSQL Schema (6 Core Tables)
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

-- Member-only saved favorite facilities with optional personal accessibility notes
CREATE TABLE IF NOT EXISTS public.user_bookmarks (
    bookmark_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES public.users(user_id) ON DELETE CASCADE,
    facility_id BIGINT NOT NULL REFERENCES public.facilities(facility_id) ON DELETE CASCADE,
    personal_note TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_user_bookmarks_user_facility UNIQUE (user_id, facility_id),
    CONSTRAINT chk_user_bookmarks_note_len CHECK (char_length(personal_note) <= 240)
);

CREATE INDEX IF NOT EXISTS idx_user_bookmarks_user_id ON public.user_bookmarks(user_id);
CREATE INDEX IF NOT EXISTS idx_user_bookmarks_facility_id ON public.user_bookmarks(facility_id);
