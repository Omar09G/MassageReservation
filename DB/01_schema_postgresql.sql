\connect massage_reservation

BEGIN;

CREATE SCHEMA IF NOT EXISTS massage_reservation;
SET search_path TO massage_reservation, public;
SET TIME ZONE 'America/Mexico_City';

CREATE OR REPLACE FUNCTION massage_reservation.mx_now()
RETURNS TIMESTAMP WITHOUT TIME ZONE
LANGUAGE SQL
AS $$
    SELECT timezone('America/Mexico_City', now())::timestamp;
$$;

CREATE OR REPLACE FUNCTION set_updated_at_local()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at_local := massage_reservation.mx_now();
    RETURN NEW;
END;
$$;

SET search_path = massage_reservation, public;

CREATE TABLE system_setting (
    setting_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    setting_key VARCHAR(100) NOT NULL UNIQUE,
    setting_value VARCHAR(255) NOT NULL,
    description VARCHAR(255),
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE user_type_catalog (
    user_type_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE user_status_catalog (
    user_status_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE role (
    role_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    is_system BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE permission (
    permission_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    module_key VARCHAR(60) NOT NULL,
    action_key VARCHAR(60) NOT NULL,
    code VARCHAR(150) NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE role_permission (
    role_permission_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    role_id BIGINT NOT NULL REFERENCES role(role_id) ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permission(permission_id) ON DELETE CASCADE,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    UNIQUE (role_id, permission_id)
);

CREATE TABLE day_of_week_catalog (
    day_of_week_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    iso_day_number SMALLINT NOT NULL UNIQUE CHECK (iso_day_number BETWEEN 1 AND 7),
    code VARCHAR(15) NOT NULL UNIQUE,
    name VARCHAR(30) NOT NULL,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE service_location_type_catalog (
    service_location_type_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE reservation_status_catalog (
    reservation_status_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    is_terminal BOOLEAN NOT NULL DEFAULT FALSE,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE notification_channel_catalog (
    notification_channel_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE notification_status_catalog (
    notification_status_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE massage_category_catalog (
    massage_category_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE app_user (
    user_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_type_id BIGINT NOT NULL REFERENCES user_type_catalog(user_type_id),
    user_status_id BIGINT NOT NULL REFERENCES user_status_catalog(user_status_id),
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(25),
    birth_date DATE,
    last_login_at_local TIMESTAMP WITHOUT TIME ZONE,
    failed_login_attempts INTEGER NOT NULL DEFAULT 0 CHECK (failed_login_attempts >= 0),
    must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by_user_id BIGINT,
    updated_by_user_id BIGINT,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

ALTER TABLE app_user
    ADD CONSTRAINT fk_app_user_created_by
    FOREIGN KEY (created_by_user_id) REFERENCES app_user(user_id) ON DELETE SET NULL;

ALTER TABLE app_user
    ADD CONSTRAINT fk_app_user_updated_by
    FOREIGN KEY (updated_by_user_id) REFERENCES app_user(user_id) ON DELETE SET NULL;

CREATE TABLE user_role (
    user_role_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES role(role_id) ON DELETE CASCADE,
    assigned_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    assigned_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    UNIQUE (user_id, role_id)
);

CREATE TABLE customer_profile (
    customer_profile_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES app_user(user_id) ON DELETE CASCADE,
    preferred_notification_channel_id BIGINT REFERENCES notification_channel_catalog(notification_channel_id),
    emergency_contact_name VARCHAR(120),
    emergency_contact_phone VARCHAR(25),
    medical_notes TEXT,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE therapist_profile (
    therapist_profile_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES app_user(user_id) ON DELETE CASCADE,
    professional_license VARCHAR(80),
    biography TEXT,
    years_of_experience INTEGER CHECK (years_of_experience >= 0),
    can_local_service BOOLEAN NOT NULL DEFAULT TRUE,
    can_home_service BOOLEAN NOT NULL DEFAULT TRUE,
    home_service_extra_pct FLOAT NOT NULL DEFAULT 0 CHECK (home_service_extra_pct >= 0),
    base_currency_code VARCHAR NOT NULL DEFAULT 'MXN',
    approval_required BOOLEAN NOT NULL DEFAULT TRUE,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE admin_profile (
    admin_profile_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES app_user(user_id) ON DELETE CASCADE,
    internal_code VARCHAR(50),
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE therapist_location (
    therapist_location_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    therapist_user_id BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
    location_name VARCHAR(120) NOT NULL,
    street VARCHAR(150) NOT NULL,
    external_number VARCHAR(20),
    internal_number VARCHAR(20),
    neighborhood VARCHAR(120),
    city VARCHAR(120) NOT NULL,
    state VARCHAR(120) NOT NULL,
    postal_code VARCHAR(12),
    references_text VARCHAR(255),
    latitude NUMERIC(10,7),
    longitude NUMERIC(10,7),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    updated_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE therapist_booking_policy (
    therapist_booking_policy_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    therapist_user_id BIGINT NOT NULL UNIQUE REFERENCES app_user(user_id) ON DELETE CASCADE,
    min_booking_time_local TIME NOT NULL,
    max_booking_time_local TIME NOT NULL,
    slot_interval_minutes SMALLINT NOT NULL DEFAULT 30 CHECK (slot_interval_minutes > 0),
    min_advance_hours SMALLINT NOT NULL DEFAULT 2 CHECK (min_advance_hours >= 0),
    max_advance_days SMALLINT NOT NULL DEFAULT 60 CHECK (max_advance_days > 0),
    default_session_minutes SMALLINT NOT NULL DEFAULT 60 CHECK (default_session_minutes > 0),
    created_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    updated_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    CHECK (min_booking_time_local < max_booking_time_local)
);

CREATE TABLE therapist_availability (
    therapist_availability_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    therapist_user_id BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
    day_of_week_id BIGINT NOT NULL REFERENCES day_of_week_catalog(day_of_week_id),
    start_time_local TIME NOT NULL,
    end_time_local TIME NOT NULL,
    valid_from DATE,
    valid_to DATE,
    service_location_type_id BIGINT REFERENCES service_location_type_catalog(service_location_type_id),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    updated_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    CHECK (start_time_local < end_time_local),
    CHECK (valid_to IS NULL OR valid_from IS NULL OR valid_from <= valid_to)
);

CREATE TABLE therapist_unavailability (
    therapist_unavailability_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    therapist_user_id BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
    unavailable_start_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    unavailable_end_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    reason VARCHAR(255) NOT NULL,
    created_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    updated_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    CHECK (unavailable_start_at_local < unavailable_end_at_local)
);

CREATE TABLE massage_type (
    massage_type_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    massage_category_id BIGINT REFERENCES massage_category_catalog(massage_category_id),
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    duration_minutes SMALLINT NOT NULL CHECK (duration_minutes > 0),
    local_price NUMERIC(10,2) NOT NULL CHECK (local_price >= 0),
    home_service_extra_pct NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (home_service_extra_pct >= 0),
    currency_code VARCHAR(3) NOT NULL DEFAULT 'MXN',
    allows_local_service BOOLEAN NOT NULL DEFAULT TRUE,
    allows_home_service BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    updated_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE massage_package (
    massage_package_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    total_duration_minutes SMALLINT NOT NULL CHECK (total_duration_minutes > 0),
    local_price NUMERIC(10,2) NOT NULL CHECK (local_price >= 0),
    home_service_extra_pct NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (home_service_extra_pct >= 0),
    currency_code VARCHAR(3) NOT NULL DEFAULT 'MXN',
    allows_local_service BOOLEAN NOT NULL DEFAULT TRUE,
    allows_home_service BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    updated_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE massage_package_detail (
    massage_package_detail_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    massage_package_id BIGINT NOT NULL REFERENCES massage_package(massage_package_id) ON DELETE CASCADE,
    massage_type_id BIGINT NOT NULL REFERENCES massage_type(massage_type_id),
    sequence_number SMALLINT NOT NULL CHECK (sequence_number > 0),
    minutes_in_package SMALLINT NOT NULL CHECK (minutes_in_package > 0),
    quantity SMALLINT NOT NULL DEFAULT 1 CHECK (quantity > 0),
    notes VARCHAR(255),
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    UNIQUE (massage_package_id, sequence_number)
);

CREATE TABLE reservation (
    reservation_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    folio VARCHAR(40) NOT NULL UNIQUE,
    customer_user_id BIGINT NOT NULL REFERENCES app_user(user_id),
    therapist_user_id BIGINT NOT NULL REFERENCES app_user(user_id),
    massage_type_id BIGINT REFERENCES massage_type(massage_type_id),
    massage_package_id BIGINT REFERENCES massage_package(massage_package_id),
    service_location_type_id BIGINT NOT NULL REFERENCES service_location_type_catalog(service_location_type_id),
    therapist_location_id BIGINT REFERENCES therapist_location(therapist_location_id),
    service_address_line VARCHAR(180),
    service_neighborhood VARCHAR(120),
    service_city VARCHAR(120),
    service_state VARCHAR(120),
    service_postal_code VARCHAR(12),
    service_reference VARCHAR(255),
    service_latitude NUMERIC(10,7),
    service_longitude NUMERIC(10,7),
    scheduled_start_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    scheduled_end_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    requested_duration_minutes SMALLINT NOT NULL CHECK (requested_duration_minutes > 0),
    base_price NUMERIC(10,2) NOT NULL CHECK (base_price >= 0),
    home_service_extra_pct NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (home_service_extra_pct >= 0),
    home_service_extra_amount NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (home_service_extra_amount >= 0),
    total_price NUMERIC(10,2) NOT NULL CHECK (total_price >= 0),
    reservation_status_id BIGINT NOT NULL REFERENCES reservation_status_catalog(reservation_status_id),
    customer_notes TEXT,
    therapist_notes TEXT,
    approved_at_local TIMESTAMP WITHOUT TIME ZONE,
    cancelled_at_local TIMESTAMP WITHOUT TIME ZONE,
    completed_at_local TIMESTAMP WITHOUT TIME ZONE,
    created_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    updated_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    CHECK (scheduled_start_at_local < scheduled_end_at_local),
    CHECK (
        (massage_type_id IS NOT NULL AND massage_package_id IS NULL)
        OR
        (massage_type_id IS NULL AND massage_package_id IS NOT NULL)
    )
);

CREATE TABLE reservation_status_history (
    reservation_status_history_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reservation_id BIGINT NOT NULL REFERENCES reservation(reservation_id) ON DELETE CASCADE,
    from_status_id BIGINT REFERENCES reservation_status_catalog(reservation_status_id),
    to_status_id BIGINT NOT NULL REFERENCES reservation_status_catalog(reservation_status_id),
    changed_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    change_reason VARCHAR(255),
    changed_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE reservation_reschedule_proposal (
    reservation_reschedule_proposal_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reservation_id BIGINT NOT NULL REFERENCES reservation(reservation_id) ON DELETE CASCADE,
    proposed_by_user_id BIGINT NOT NULL REFERENCES app_user(user_id),
    current_start_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    current_end_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    proposed_start_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    proposed_end_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    proposal_status VARCHAR(30) NOT NULL DEFAULT 'PENDING'
        CHECK (proposal_status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED')),
    message_to_customer VARCHAR(255),
    responded_by_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    responded_at_local TIMESTAMP WITHOUT TIME ZONE,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    CHECK (current_start_at_local < current_end_at_local),
    CHECK (proposed_start_at_local < proposed_end_at_local)
);

CREATE TABLE notification (
    notification_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reservation_id BIGINT REFERENCES reservation(reservation_id) ON DELETE CASCADE,
    sender_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    recipient_user_id BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
    therapist_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    customer_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    notification_channel_id BIGINT NOT NULL REFERENCES notification_channel_catalog(notification_channel_id),
    notification_status_id BIGINT NOT NULL REFERENCES notification_status_catalog(notification_status_id),
    notification_type VARCHAR(50) NOT NULL,
    title VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    payload_json JSONB,
    sent_at_local TIMESTAMP WITHOUT TIME ZONE,
    read_at_local TIMESTAMP WITHOUT TIME ZONE,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now(),
    updated_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE TABLE audit_event (
    audit_event_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    actor_role_id BIGINT REFERENCES role(role_id) ON DELETE SET NULL,
    customer_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    therapist_user_id BIGINT REFERENCES app_user(user_id) ON DELETE SET NULL,
    reservation_id BIGINT REFERENCES reservation(reservation_id) ON DELETE SET NULL,
    entity_table VARCHAR(100) NOT NULL,
    entity_id BIGINT,
    action_code VARCHAR(80) NOT NULL,
    event_description VARCHAR(255) NOT NULL,
    old_values_json JSONB,
    new_values_json JSONB,
    ip_address VARCHAR(45),
    admin_only BOOLEAN NOT NULL DEFAULT TRUE,
    created_at_local TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT mx_now()
);

CREATE INDEX idx_app_user_type ON app_user(user_type_id);
CREATE INDEX idx_app_user_status ON app_user(user_status_id);
CREATE INDEX idx_therapist_location_user ON therapist_location(therapist_user_id);
CREATE INDEX idx_therapist_availability_user_day ON therapist_availability(therapist_user_id, day_of_week_id);
CREATE INDEX idx_therapist_unavailability_user ON therapist_unavailability(therapist_user_id);
CREATE INDEX idx_reservation_customer ON reservation(customer_user_id);
CREATE INDEX idx_reservation_therapist ON reservation(therapist_user_id);
CREATE INDEX idx_reservation_status ON reservation(reservation_status_id);
CREATE INDEX idx_reservation_schedule ON reservation(scheduled_start_at_local, scheduled_end_at_local);
CREATE INDEX idx_notification_recipient_status ON notification(recipient_user_id, notification_status_id);
CREATE INDEX idx_audit_actor ON audit_event(actor_user_id);
CREATE INDEX idx_audit_customer ON audit_event(customer_user_id);
CREATE INDEX idx_audit_therapist ON audit_event(therapist_user_id);
CREATE INDEX idx_audit_reservation ON audit_event(reservation_id);
CREATE INDEX idx_reservation_customer_status_date ON reservation(customer_user_id, reservation_status_id, scheduled_start_at_local);
CREATE INDEX idx_reservation_therapist_status_date ON reservation(therapist_user_id, reservation_status_id, scheduled_start_at_local);

CREATE TRIGGER trg_system_setting_updated_at
BEFORE UPDATE ON system_setting
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_user_type_catalog_updated_at
BEFORE UPDATE ON user_type_catalog
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_user_status_catalog_updated_at
BEFORE UPDATE ON user_status_catalog
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_role_updated_at
BEFORE UPDATE ON role
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_permission_updated_at
BEFORE UPDATE ON permission
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_day_of_week_catalog_updated_at
BEFORE UPDATE ON day_of_week_catalog
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_service_location_type_catalog_updated_at
BEFORE UPDATE ON service_location_type_catalog
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_reservation_status_catalog_updated_at
BEFORE UPDATE ON reservation_status_catalog
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_notification_channel_catalog_updated_at
BEFORE UPDATE ON notification_channel_catalog
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_notification_status_catalog_updated_at
BEFORE UPDATE ON notification_status_catalog
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_massage_category_catalog_updated_at
BEFORE UPDATE ON massage_category_catalog
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_app_user_updated_at
BEFORE UPDATE ON app_user
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_customer_profile_updated_at
BEFORE UPDATE ON customer_profile
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_therapist_profile_updated_at
BEFORE UPDATE ON therapist_profile
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_admin_profile_updated_at
BEFORE UPDATE ON admin_profile
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_therapist_location_updated_at
BEFORE UPDATE ON therapist_location
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_therapist_booking_policy_updated_at
BEFORE UPDATE ON therapist_booking_policy
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_therapist_availability_updated_at
BEFORE UPDATE ON therapist_availability
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_therapist_unavailability_updated_at
BEFORE UPDATE ON therapist_unavailability
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_massage_type_updated_at
BEFORE UPDATE ON massage_type
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_massage_package_updated_at
BEFORE UPDATE ON massage_package
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_massage_package_detail_updated_at
BEFORE UPDATE ON massage_package_detail
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_reservation_updated_at
BEFORE UPDATE ON reservation
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_reservation_reschedule_proposal_updated_at
BEFORE UPDATE ON reservation_reschedule_proposal
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

CREATE TRIGGER trg_notification_updated_at
BEFORE UPDATE ON notification
FOR EACH ROW
EXECUTE FUNCTION set_updated_at_local();

INSERT INTO system_setting (setting_key, setting_value, description)
VALUES
    ('APP_TIMEZONE', 'America/Mexico_City', 'Zona horaria oficial de la aplicacion'),
    ('DEFAULT_CURRENCY', 'MXN', 'Moneda base para reservaciones y catalogos'),
    ('DEFAULT_HOME_SERVICE_EXTRA_PCT', '15.00', 'Cargo porcentual por servicio a domicilio');

INSERT INTO user_type_catalog (code, name, description)
VALUES
    ('ADMINISTRATOR', 'Administrador', 'Gestion total del sistema'),
    ('CUSTOMER', 'Usuario reservante', 'Usuario que solicita reservaciones'),
    ('THERAPIST', 'Masajista', 'Usuario que presta el servicio de masaje');

INSERT INTO user_status_catalog (code, name, description)
VALUES
    ('ACTIVE', 'Activo', 'Usuario habilitado para usar la plataforma'),
    ('INACTIVE', 'Inactivo', 'Usuario deshabilitado temporalmente'),
    ('BLOCKED', 'Bloqueado', 'Usuario bloqueado por seguridad');

INSERT INTO role (code, name, description)
VALUES
    ('ROLE_ADMIN', 'Administrador', 'Acceso completo a catalogos, usuarios, reservaciones y auditoria'),
    ('ROLE_CUSTOMER', 'Reservante', 'Puede crear y consultar sus propias reservaciones'),
    ('ROLE_THERAPIST', 'Masajista', 'Puede administrar disponibilidad y atender reservaciones asignadas');

INSERT INTO permission (module_key, action_key, code, description)
VALUES
    ('AUTH', 'LOGIN', 'AUTH.LOGIN', 'Iniciar sesion en la aplicacion'),
    ('USERS', 'VIEW_SELF', 'USERS.VIEW_SELF', 'Consultar el propio perfil'),
    ('USERS', 'UPDATE_SELF', 'USERS.UPDATE_SELF', 'Actualizar el propio perfil'),
    ('RESERVATIONS', 'CREATE', 'RESERVATIONS.CREATE', 'Crear reservaciones'),
    ('RESERVATIONS', 'VIEW_OWN', 'RESERVATIONS.VIEW_OWN', 'Consultar reservaciones propias'),
    ('RESERVATIONS', 'APPROVE', 'RESERVATIONS.APPROVE', 'Aprobar reservaciones asignadas'),
    ('RESERVATIONS', 'CANCEL', 'RESERVATIONS.CANCEL', 'Cancelar reservaciones propias o asignadas'),
    ('RESERVATIONS', 'RESCHEDULE', 'RESERVATIONS.RESCHEDULE', 'Proponer o aceptar cambios de horario'),
    ('THERAPIST_AVAILABILITY', 'MANAGE', 'THERAPIST_AVAILABILITY.MANAGE', 'Administrar disponibilidad de masajista'),
    ('CATALOGS', 'READ', 'CATALOGS.READ', 'Consultar catalogos publicos'),
    ('NOTIFICATIONS', 'VIEW_OWN', 'NOTIFICATIONS.VIEW_OWN', 'Consultar notificaciones propias'),
    ('AUDIT', 'VIEW_ALL', 'AUDIT.VIEW_ALL', 'Consultar todos los movimientos del sistema'),
    ('ADMIN', 'MANAGE_ALL', 'ADMIN.MANAGE_ALL', 'Administrar catalogos, usuarios, reservaciones y bitacoras');

INSERT INTO role_permission (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM role r
JOIN permission p ON p.code IN (
    'AUTH.LOGIN',
    'USERS.VIEW_SELF',
    'USERS.UPDATE_SELF',
    'RESERVATIONS.CREATE',
    'RESERVATIONS.VIEW_OWN',
    'RESERVATIONS.CANCEL',
    'RESERVATIONS.RESCHEDULE',
    'CATALOGS.READ',
    'NOTIFICATIONS.VIEW_OWN'
)
WHERE r.code = 'ROLE_CUSTOMER';

INSERT INTO role_permission (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM role r
JOIN permission p ON p.code IN (
    'AUTH.LOGIN',
    'USERS.VIEW_SELF',
    'USERS.UPDATE_SELF',
    'RESERVATIONS.VIEW_OWN',
    'RESERVATIONS.APPROVE',
    'RESERVATIONS.CANCEL',
    'RESERVATIONS.RESCHEDULE',
    'THERAPIST_AVAILABILITY.MANAGE',
    'CATALOGS.READ',
    'NOTIFICATIONS.VIEW_OWN'
)
WHERE r.code = 'ROLE_THERAPIST';

INSERT INTO role_permission (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM role r
JOIN permission p ON p.code IN (
    'AUTH.LOGIN',
    'USERS.VIEW_SELF',
    'USERS.UPDATE_SELF',
    'RESERVATIONS.CREATE',
    'RESERVATIONS.VIEW_OWN',
    'RESERVATIONS.APPROVE',
    'RESERVATIONS.CANCEL',
    'RESERVATIONS.RESCHEDULE',
    'THERAPIST_AVAILABILITY.MANAGE',
    'CATALOGS.READ',
    'NOTIFICATIONS.VIEW_OWN',
    'AUDIT.VIEW_ALL',
    'ADMIN.MANAGE_ALL'
)
WHERE r.code = 'ROLE_ADMIN';

INSERT INTO day_of_week_catalog (iso_day_number, code, name)
VALUES
    (1, 'MONDAY', 'Lunes'),
    (2, 'TUESDAY', 'Martes'),
    (3, 'WEDNESDAY', 'Miercoles'),
    (4, 'THURSDAY', 'Jueves'),
    (5, 'FRIDAY', 'Viernes'),
    (6, 'SATURDAY', 'Sabado'),
    (7, 'SUNDAY', 'Domingo');

INSERT INTO service_location_type_catalog (code, name, description)
VALUES
    ('LOCAL', 'Local del masajista', 'Servicio en el local o cabina del masajista'),
    ('HOME', 'Domicilio del cliente', 'Servicio a domicilio con cargo adicional');

INSERT INTO reservation_status_catalog (code, name, description, is_terminal)
VALUES
    ('PENDING_APPROVAL', 'Pendiente de aprobacion', 'Reservacion creada por el cliente y pendiente de revision del masajista', FALSE),
    ('APPROVED', 'Aprobada', 'Reservacion aceptada por el masajista', FALSE),
    ('RESCHEDULE_PROPOSED', 'Cambio de horario propuesto', 'El masajista propuso un nuevo horario', FALSE),
    ('RESCHEDULED', 'Reagendada', 'Reservacion confirmada con nuevo horario', FALSE),
    ('CANCELLED_BY_CUSTOMER', 'Cancelada por cliente', 'El cliente cancelo la reservacion', TRUE),
    ('CANCELLED_BY_THERAPIST', 'Cancelada por masajista', 'El masajista cancelo la reservacion', TRUE),
    ('REJECTED', 'Rechazada', 'Reservacion rechazada por el masajista', TRUE),
    ('COMPLETED', 'Completada', 'Servicio concluido', TRUE),
    ('NO_SHOW', 'No asistio', 'Alguna de las partes no se presento', TRUE);

INSERT INTO notification_channel_catalog (code, name, description)
VALUES
    ('IN_APP', 'Interna', 'Notificacion dentro de la aplicacion'),
    ('EMAIL', 'Correo electronico', 'Notificacion enviada por correo'),
    ('SMS', 'SMS', 'Notificacion enviada por mensaje SMS'),
    ('WHATSAPP', 'WhatsApp', 'Notificacion enviada por WhatsApp');

INSERT INTO notification_status_catalog (code, name, description)
VALUES
    ('PENDING', 'Pendiente', 'Notificacion pendiente por enviar'),
    ('SENT', 'Enviada', 'Notificacion enviada al destinatario'),
    ('READ', 'Leida', 'Notificacion ya consultada'),
    ('FAILED', 'Fallida', 'La entrega de la notificacion fallo');

INSERT INTO massage_category_catalog (code, name, description)
VALUES
    ('RELAX', 'Relajante', 'Masajes orientados a relajacion general'),
    ('THERAPEUTIC', 'Terapeutico', 'Masajes con enfoque de alivio muscular'),
    ('SPORT', 'Deportivo', 'Masajes de preparacion o recuperacion deportiva'),
    ('SPECIAL', 'Especializado', 'Masajes con enfoque particular o personalizado');

CREATE OR REPLACE VIEW vw_admin_all_movements AS
SELECT
    ae.audit_event_id,
    ae.actor_user_id,
    ae.customer_user_id,
    ae.therapist_user_id,
    ae.reservation_id,
    ae.entity_table,
    ae.entity_id,
    ae.action_code,
    ae.event_description,
    ae.admin_only,
    ae.created_at_local
FROM audit_event ae;

CREATE OR REPLACE VIEW vw_customer_reservations AS
SELECT
    r.reservation_id,
    r.customer_user_id,
    r.therapist_user_id,
    r.folio,
    r.scheduled_start_at_local,
    r.scheduled_end_at_local,
    r.total_price,
    rs.code AS reservation_status_code,
    rs.name AS reservation_status_name,
    r.created_at_local,
    r.updated_at_local
FROM reservation r
JOIN reservation_status_catalog rs ON rs.reservation_status_id = r.reservation_status_id;

CREATE OR REPLACE VIEW vw_therapist_reservations AS
SELECT
    r.reservation_id,
    r.customer_user_id,
    r.therapist_user_id,
    r.folio,
    r.scheduled_start_at_local,
    r.scheduled_end_at_local,
    r.total_price,
    rs.code AS reservation_status_code,
    rs.name AS reservation_status_name,
    r.created_at_local,
    r.updated_at_local
FROM reservation r
JOIN reservation_status_catalog rs ON rs.reservation_status_id = r.reservation_status_id;

COMMIT;
