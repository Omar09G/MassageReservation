\connect massage_reservation

BEGIN;

SET search_path TO massage_reservation, public;
SET TIME ZONE 'America/Mexico_City';

INSERT INTO app_user (
    user_type_id,
    user_status_id,
    email,
    password_hash,
    first_name,
    last_name,
    phone_number
)
SELECT
    ut.user_type_id,
    us.user_status_id,
    sample.email,
    sample.password_hash,
    sample.first_name,
    sample.last_name,
    sample.phone_number
FROM (
    VALUES
        ('ADMINISTRATOR', 'ACTIVE', 'admin@massage.local', '$2a$10$adminExampleHashReplaceInRealEnv', 'Ana', 'Admin', '5510000001'),
        ('CUSTOMER', 'ACTIVE', 'cliente@massage.local', '$2a$10$customerExampleHashReplaceInRealEnv', 'Carlos', 'Cliente', '5510000002'),
        ('THERAPIST', 'ACTIVE', 'masajista@massage.local', '$2a$10$therapistExampleHashReplaceInRealEnv', 'Maria', 'Masajista', '5510000003')
) AS sample(user_type_code, user_status_code, email, password_hash, first_name, last_name, phone_number)
JOIN user_type_catalog ut ON ut.code = sample.user_type_code
JOIN user_status_catalog us ON us.code = sample.user_status_code
WHERE NOT EXISTS (
    SELECT 1
    FROM app_user u
    WHERE u.email = sample.email
);

INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM (
    VALUES
        ('admin@massage.local', 'ROLE_ADMIN'),
        ('cliente@massage.local', 'ROLE_CUSTOMER'),
        ('masajista@massage.local', 'ROLE_THERAPIST')
) AS sample(email, role_code)
JOIN app_user u ON u.email = sample.email
JOIN role r ON r.code = sample.role_code
ON CONFLICT (user_id, role_id) DO NOTHING;

INSERT INTO admin_profile (user_id, internal_code)
SELECT u.user_id, 'ADM-001'
FROM app_user u
WHERE u.email = 'admin@massage.local'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO customer_profile (
    user_id,
    preferred_notification_channel_id,
    emergency_contact_name,
    emergency_contact_phone,
    medical_notes
)
SELECT
    u.user_id,
    nc.notification_channel_id,
    'Laura Cliente',
    '5510000010',
    'Prefiere masaje relajante y sin aceites con aroma fuerte.'
FROM app_user u
JOIN notification_channel_catalog nc ON nc.code = 'WHATSAPP'
WHERE u.email = 'cliente@massage.local'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO therapist_profile (
    user_id,
    professional_license,
    biography,
    years_of_experience,
    can_local_service,
    can_home_service,
    home_service_extra_pct,
    base_currency_code,
    approval_required
)
SELECT
    u.user_id,
    'MX-MSG-0001',
    'Especialista en masaje relajante y terapeutico.',
    7,
    TRUE,
    TRUE,
    15.00,
    'MXN',
    TRUE
FROM app_user u
WHERE u.email = 'masajista@massage.local'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO therapist_location (
    therapist_user_id,
    location_name,
    street,
    external_number,
    neighborhood,
    city,
    state,
    postal_code,
    references_text,
    is_primary,
    created_by_user_id
)
SELECT
    therapist.user_id,
    'Cabina Roma Norte',
    'Av. Sonora',
    '123',
    'Roma Norte',
    'Ciudad de Mexico',
    'CDMX',
    '06700',
    'Entre Medellin y Monterrey',
    TRUE,
    admin.user_id
FROM app_user therapist
JOIN app_user admin ON admin.email = 'admin@massage.local'
WHERE therapist.email = 'masajista@massage.local'
  AND NOT EXISTS (
      SELECT 1
      FROM therapist_location tl
      WHERE tl.therapist_user_id = therapist.user_id
        AND tl.location_name = 'Cabina Roma Norte'
  );

INSERT INTO therapist_booking_policy (
    therapist_user_id,
    min_booking_time_local,
    max_booking_time_local,
    slot_interval_minutes,
    min_advance_hours,
    max_advance_days,
    default_session_minutes,
    created_by_user_id
)
SELECT
    therapist.user_id,
    TIME '09:00',
    TIME '20:00',
    30,
    2,
    45,
    60,
    therapist.user_id
FROM app_user therapist
WHERE therapist.email = 'masajista@massage.local'
ON CONFLICT (therapist_user_id) DO NOTHING;

INSERT INTO therapist_availability (
    therapist_user_id,
    day_of_week_id,
    start_time_local,
    end_time_local,
    service_location_type_id,
    active,
    created_by_user_id
)
SELECT
    therapist.user_id,
    dow.day_of_week_id,
    TIME '09:00',
    TIME '18:00',
    slt.service_location_type_id,
    TRUE,
    therapist.user_id
FROM app_user therapist
JOIN day_of_week_catalog dow ON dow.code IN ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY')
JOIN service_location_type_catalog slt ON slt.code = 'LOCAL'
WHERE therapist.email = 'masajista@massage.local'
  AND NOT EXISTS (
      SELECT 1
      FROM therapist_availability ta
      WHERE ta.therapist_user_id = therapist.user_id
        AND ta.day_of_week_id = dow.day_of_week_id
        AND ta.start_time_local = TIME '09:00'
        AND ta.end_time_local = TIME '18:00'
  );

INSERT INTO therapist_availability (
    therapist_user_id,
    day_of_week_id,
    start_time_local,
    end_time_local,
    service_location_type_id,
    active,
    created_by_user_id
)
SELECT
    therapist.user_id,
    dow.day_of_week_id,
    TIME '10:00',
    TIME '16:00',
    slt.service_location_type_id,
    TRUE,
    therapist.user_id
FROM app_user therapist
JOIN day_of_week_catalog dow ON dow.code = 'SATURDAY'
JOIN service_location_type_catalog slt ON slt.code = 'HOME'
WHERE therapist.email = 'masajista@massage.local'
  AND NOT EXISTS (
      SELECT 1
      FROM therapist_availability ta
      WHERE ta.therapist_user_id = therapist.user_id
        AND ta.day_of_week_id = dow.day_of_week_id
        AND ta.start_time_local = TIME '10:00'
        AND ta.end_time_local = TIME '16:00'
  );

INSERT INTO massage_type (
    massage_category_id,
    code,
    name,
    description,
    duration_minutes,
    local_price,
    home_service_extra_pct,
    currency_code,
    allows_local_service,
    allows_home_service
)
SELECT
    mc.massage_category_id,
    sample.code,
    sample.name,
    sample.description,
    sample.duration_minutes,
    sample.local_price,
    sample.home_service_extra_pct,
    'MXN',
    TRUE,
    TRUE
FROM (
    VALUES
        ('RELAX', 'RELAX_60', 'Masaje relajante 60 min', 'Sesión enfocada en relajacion general.', 60, 650.00, 15.00),
        ('THERAPEUTIC', 'THERAPY_90', 'Masaje terapeutico 90 min', 'Sesión para descarga muscular y puntos de tension.', 90, 980.00, 18.00),
        ('SPORT', 'SPORT_60', 'Masaje deportivo 60 min', 'Masaje para recuperacion deportiva.', 60, 720.00, 15.00)
) AS sample(category_code, code, name, description, duration_minutes, local_price, home_service_extra_pct)
JOIN massage_category_catalog mc ON mc.code = sample.category_code
WHERE NOT EXISTS (
    SELECT 1
    FROM massage_type mt
    WHERE mt.code = sample.code
);

INSERT INTO massage_package (
    code,
    name,
    description,
    total_duration_minutes,
    local_price,
    home_service_extra_pct,
    currency_code,
    allows_local_service,
    allows_home_service
)
SELECT
    'WELLNESS_PLUS',
    'Paquete Wellness Plus',
    'Combinacion de masaje relajante y terapeutico.',
    120,
    1500.00,
    15.00,
    'MXN',
    TRUE,
    TRUE
WHERE NOT EXISTS (
    SELECT 1
    FROM massage_package mp
    WHERE mp.code = 'WELLNESS_PLUS'
);

INSERT INTO massage_package_detail (
    massage_package_id,
    massage_type_id,
    sequence_number,
    minutes_in_package,
    quantity,
    notes
)
SELECT
    mp.massage_package_id,
    mt.massage_type_id,
    sample.sequence_number,
    sample.minutes_in_package,
    sample.quantity,
    sample.notes
FROM (
    VALUES
        ('WELLNESS_PLUS', 'RELAX_60', 1, 60, 1, 'Inicio con masaje relajante'),
        ('WELLNESS_PLUS', 'THERAPY_90', 2, 60, 1, 'Cierre con enfoque terapeutico')
) AS sample(package_code, massage_type_code, sequence_number, minutes_in_package, quantity, notes)
JOIN massage_package mp ON mp.code = sample.package_code
JOIN massage_type mt ON mt.code = sample.massage_type_code
WHERE NOT EXISTS (
    SELECT 1
    FROM massage_package_detail mpd
    WHERE mpd.massage_package_id = mp.massage_package_id
      AND mpd.sequence_number = sample.sequence_number
);

INSERT INTO reservation (
    folio,
    customer_user_id,
    therapist_user_id,
    massage_package_id,
    service_location_type_id,
    service_address_line,
    service_neighborhood,
    service_city,
    service_state,
    service_postal_code,
    service_reference,
    scheduled_start_at_local,
    scheduled_end_at_local,
    requested_duration_minutes,
    base_price,
    home_service_extra_pct,
    home_service_extra_amount,
    total_price,
    reservation_status_id,
    customer_notes,
    created_by_user_id
)
SELECT
    'RES-20260806-0001',
    customer.user_id,
    therapist.user_id,
    mp.massage_package_id,
    slt.service_location_type_id,
    'Calle de Ejemplo 456',
    'Del Valle',
    'Ciudad de Mexico',
    'CDMX',
    '03100',
    'Tocar timbre del departamento 302',
    TIMESTAMP '2026-08-10 11:00:00',
    TIMESTAMP '2026-08-10 13:00:00',
    120,
    1500.00,
    15.00,
    225.00,
    1725.00,
    rs.reservation_status_id,
    'Solicita enfoque en espalda y cuello.',
    customer.user_id
FROM app_user customer
JOIN app_user therapist ON therapist.email = 'masajista@massage.local'
JOIN massage_package mp ON mp.code = 'WELLNESS_PLUS'
JOIN service_location_type_catalog slt ON slt.code = 'HOME'
JOIN reservation_status_catalog rs ON rs.code = 'PENDING_APPROVAL'
WHERE customer.email = 'cliente@massage.local'
  AND NOT EXISTS (
      SELECT 1
      FROM reservation r
      WHERE r.folio = 'RES-20260806-0001'
  );

INSERT INTO reservation_status_history (
    reservation_id,
    from_status_id,
    to_status_id,
    changed_by_user_id,
    change_reason
)
SELECT
    r.reservation_id,
    NULL,
    rs.reservation_status_id,
    customer.user_id,
    'Reservacion creada por el cliente.'
FROM reservation r
JOIN reservation_status_catalog rs ON rs.code = 'PENDING_APPROVAL'
JOIN app_user customer ON customer.email = 'cliente@massage.local'
WHERE r.folio = 'RES-20260806-0001'
  AND NOT EXISTS (
      SELECT 1
      FROM reservation_status_history rsh
      WHERE rsh.reservation_id = r.reservation_id
        AND rsh.to_status_id = rs.reservation_status_id
        AND rsh.change_reason = 'Reservacion creada por el cliente.'
  );

INSERT INTO reservation_reschedule_proposal (
    reservation_id,
    proposed_by_user_id,
    current_start_at_local,
    current_end_at_local,
    proposed_start_at_local,
    proposed_end_at_local,
    proposal_status,
    message_to_customer
)
SELECT
    r.reservation_id,
    therapist.user_id,
    TIMESTAMP '2026-08-10 11:00:00',
    TIMESTAMP '2026-08-10 13:00:00',
    TIMESTAMP '2026-08-10 12:00:00',
    TIMESTAMP '2026-08-10 14:00:00',
    'PENDING',
    'Propongo mover la sesion una hora mas tarde por ajuste de agenda.'
FROM reservation r
JOIN app_user therapist ON therapist.email = 'masajista@massage.local'
WHERE r.folio = 'RES-20260806-0001'
  AND NOT EXISTS (
      SELECT 1
      FROM reservation_reschedule_proposal rrp
      WHERE rrp.reservation_id = r.reservation_id
        AND rrp.proposed_start_at_local = TIMESTAMP '2026-08-10 12:00:00'
  );

INSERT INTO notification (
    reservation_id,
    sender_user_id,
    recipient_user_id,
    therapist_user_id,
    customer_user_id,
    notification_channel_id,
    notification_status_id,
    notification_type,
    title,
    message,
    payload_json,
    sent_at_local
)
SELECT
    r.reservation_id,
    therapist.user_id,
    customer.user_id,
    therapist.user_id,
    customer.user_id,
    nc.notification_channel_id,
    ns.notification_status_id,
    'RESCHEDULE_PROPOSAL',
    'Cambio de horario propuesto',
    'Tu masajista propuso cambiar la reservacion RES-20260806-0001 a las 12:00.',
    jsonb_build_object(
        'folio', r.folio,
        'proposed_start_at_local', '2026-08-10 12:00:00',
        'proposed_end_at_local', '2026-08-10 14:00:00'
    ),
    TIMESTAMP '2026-08-06 22:00:00'
FROM reservation r
JOIN app_user therapist ON therapist.email = 'masajista@massage.local'
JOIN app_user customer ON customer.email = 'cliente@massage.local'
JOIN notification_channel_catalog nc ON nc.code = 'IN_APP'
JOIN notification_status_catalog ns ON ns.code = 'SENT'
WHERE r.folio = 'RES-20260806-0001'
  AND NOT EXISTS (
      SELECT 1
      FROM notification n
      WHERE n.reservation_id = r.reservation_id
        AND n.notification_type = 'RESCHEDULE_PROPOSAL'
  );

INSERT INTO audit_event (
    actor_user_id,
    actor_role_id,
    customer_user_id,
    therapist_user_id,
    reservation_id,
    entity_table,
    entity_id,
    action_code,
    event_description,
    old_values_json,
    new_values_json,
    ip_address,
    admin_only
)
SELECT
    therapist.user_id,
    role_therapist.role_id,
    customer.user_id,
    therapist.user_id,
    r.reservation_id,
    'reservation_reschedule_proposal',
    rrp.reservation_reschedule_proposal_id,
    'RESERVATION.RESCHEDULE_PROPOSED',
    'El masajista propuso un cambio de horario para la reservacion.',
    jsonb_build_object(
        'scheduled_start_at_local', '2026-08-10 11:00:00',
        'scheduled_end_at_local', '2026-08-10 13:00:00'
    ),
    jsonb_build_object(
        'proposed_start_at_local', '2026-08-10 12:00:00',
        'proposed_end_at_local', '2026-08-10 14:00:00'
    ),
    '127.0.0.1',
    TRUE
FROM reservation r
JOIN reservation_reschedule_proposal rrp ON rrp.reservation_id = r.reservation_id
JOIN app_user therapist ON therapist.email = 'masajista@massage.local'
JOIN app_user customer ON customer.email = 'cliente@massage.local'
JOIN role role_therapist ON role_therapist.code = 'ROLE_THERAPIST'
WHERE r.folio = 'RES-20260806-0001'
  AND NOT EXISTS (
      SELECT 1
      FROM audit_event ae
      WHERE ae.reservation_id = r.reservation_id
        AND ae.action_code = 'RESERVATION.RESCHEDULE_PROPOSED'
  );

COMMIT;
