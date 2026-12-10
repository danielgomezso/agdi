INSERT INTO roles (id, code) VALUES
    (1, 'ADMIN'),
    (2, 'TRAINER'),
    (3, 'NUTRITIONIST'),
    (4, 'CLIENT');

INSERT INTO branches (id, name, address, phone, time_zone) VALUES
    (1, 'Vida Fitness Escazú', 'San Rafael de Escazú, Plaza Los Laureles, segundo piso', '+506 4000-0101', 'America/Costa_Rica'),
    (2, 'Vida Fitness Heredia', 'Mercedes Norte, Centro Comercial La Arboleda, local 4', '+506 4000-0102', 'America/Costa_Rica');

INSERT INTO branch_schedules (id, branch_id, iso_day_of_week, opens_at, closes_at) VALUES
    (1, 1, 1, '05:30:00', '21:30:00'),
    (2, 1, 2, '05:30:00', '21:30:00'),
    (3, 1, 3, '05:30:00', '21:30:00'),
    (4, 1, 4, '05:30:00', '21:30:00'),
    (5, 1, 5, '05:30:00', '21:30:00'),
    (6, 1, 6, '07:00:00', '16:00:00'),
    (7, 1, 7, '08:00:00', '12:00:00'),
    (8, 2, 1, '06:00:00', '21:00:00'),
    (9, 2, 2, '06:00:00', '21:00:00'),
    (10, 2, 3, '06:00:00', '21:00:00'),
    (11, 2, 4, '06:00:00', '21:00:00'),
    (12, 2, 5, '06:00:00', '21:00:00'),
    (13, 2, 6, '07:00:00', '15:00:00'),
    (14, 2, 7, '08:00:00', '12:00:00');

INSERT INTO users (id, role_id, branch_id, first_name, last_name, email) VALUES
    (1, 1, NULL, 'Sofía', 'Mora Vargas', 'sofia.mora@vidafitness.example'),
    (2, 2, NULL, 'Diego', 'Solano Ruiz', 'diego.solano@vidafitness.example'),
    (3, 2, NULL, 'Valeria', 'Rojas León', 'valeria.rojas@vidafitness.example'),
    (4, 3, NULL, 'Andrea', 'Chaves Soto', 'andrea.chaves@vidafitness.example'),
    (5, 4, 1, 'Mariana', 'Jiménez Arias', 'mariana.jimenez@example.com'),
    (6, 4, 2, 'Luis', 'Vargas Rojas', 'luis.vargas@example.com'),
    (7, 4, 2, 'Camila', 'Méndez Castro', 'camila.mendez@example.com'),
    (8, 4, 1, 'Daniel', 'Aguilar Vega', 'daniel.aguilar@example.com');

INSERT INTO staff_branches (user_id, branch_id) VALUES
    (2, 1),
    (3, 1),
    (3, 2),
    (4, 1);

INSERT INTO membership_packages (id, name, description, duration_days, price, currency_code, includes_nutrition) VALUES
    (1, 'Esencial', 'Acceso al gimnasio en tu sede y orientación inicial.', 30, 22000.00, 'CRC', 0),
    (2, 'Integral', 'Acceso a ambas sedes, rutina personalizada y seguimiento nutricional mensual.', 30, 38500.00, 'CRC', 1),
    (3, 'Trimestre Activo', 'Tres meses de acceso a ambas sedes con evaluación inicial y rutina guiada.', 90, 59000.00, 'CRC', 0);

INSERT INTO client_profiles (user_id, birth_date, joined_on, membership_status, package_id, nutrition_enabled) VALUES
    (5, '1995-04-17', '2026-09-01', 'ACTIVE', 2, TRUE),
    (6, '1989-08-23', '2026-10-03', 'OVERDUE', 1, NULL),
    (7, '1999-01-28', '2026-11-15', 'ACTIVE', 1, NULL),
    (8, '1992-06-12', '2026-10-01', 'ACTIVE', 3, NULL);

INSERT INTO anthropometric_history (id, client_id, recorded_by_id, measured_on, weight_kg, height_cm, body_fat_percent, muscle_mass_kg, waist_cm) VALUES
    (1, 5, 4, '2026-10-08', 68.40, 165.00, 28.50, 24.20, 77.00),
    (2, 5, 4, '2026-11-05', 67.90, 165.00, 27.80, 24.50, 76.00),
    (3, 5, 4, '2026-12-03', 67.60, 165.00, 27.10, 24.80, 75.50),
    (4, 7, 3, '2026-11-16', 61.20, 161.00, NULL, NULL, 72.00),
    (5, 7, 3, '2026-12-07', 61.40, 161.00, NULL, NULL, 71.50);

INSERT INTO subscriptions_payments (id, client_id, package_id, starts_on, ends_on, due_on, amount_due, currency_code, payment_status, paid_on, payment_method) VALUES
    (1, 5, 2, '2026-11-01', '2026-11-30', '2026-11-01', 38500.00, 'CRC', 'PAID', '2026-11-01', 'CARD'),
    (2, 5, 2, '2026-12-01', '2026-12-30', '2026-12-01', 38500.00, 'CRC', 'PAID', '2026-11-30', 'CARD'),
    (3, 6, 1, '2026-12-02', '2026-12-31', '2026-12-02', 22000.00, 'CRC', 'OVERDUE', NULL, NULL),
    (4, 7, 1, '2026-11-15', '2026-12-14', '2026-11-15', 22000.00, 'CRC', 'PAID', '2026-11-15', 'CARD'),
    (5, 8, 3, '2026-10-01', '2026-12-29', '2026-10-01', 59000.00, 'CRC', 'PAID', '2026-10-01', 'CARD');

INSERT INTO change_requests (id, client_id, request_type, target_package_id, details, requested_on, status) VALUES
    (1, 7, 'MEMBERSHIP', 2, 'Quiero pasar al plan Integral cuando termine mi membresía actual.', '2026-12-07', 'PENDING');

INSERT INTO exercise_catalog (id, name, muscle_group, equipment, instructions) VALUES
    (1, 'Sentadilla con mancuerna al pecho', 'Piernas y glúteos', 'Una mancuerna',
        '1. Sostén la mancuerna frente al pecho y separa los pies al ancho de los hombros. 2. Flexiona caderas y rodillas sin levantar los talones. 3. Empuja el suelo para volver a subir.'),
    (2, 'Remo sentado en polea', 'Espalda', 'Polea baja y agarre neutro',
        '1. Siéntate con los pies apoyados y la espalda estable. 2. Lleva el agarre hacia el abdomen con los codos cerca del cuerpo. 3. Extiende los brazos lentamente.'),
    (3, 'Press de pecho con mancuernas', 'Pecho y tríceps', 'Banco plano y dos mancuernas',
        '1. Acuéstate con los pies firmes en el suelo. 2. Baja las mancuernas en línea con el pecho de forma controlada. 3. Empuja hacia arriba manteniendo las muñecas alineadas.'),
    (4, 'Puente de glúteos', 'Glúteos', 'Colchoneta',
        '1. Acuéstate boca arriba con las rodillas flexionadas. 2. Presiona los talones y eleva la cadera hasta alinear hombros, cadera y rodillas. 3. Baja la cadera con control.'),
    (5, 'Plancha de antebrazos', 'Abdomen', 'Colchoneta',
        '1. Coloca los codos debajo de los hombros. 2. Extiende las piernas y mantén el cuerpo alineado. 3. Respira con normalidad durante el tiempo indicado.'),
    (6, 'Caminata en banda', 'Acondicionamiento cardiovascular', 'Caminadora',
        '1. Coloca el seguro y empieza a velocidad baja. 2. Ajusta el ritmo hasta que puedas caminar de forma sostenida. 3. Reduce la velocidad y detén la banda antes de bajar.');

INSERT INTO routines (id, client_id, trainer_id, name, goal, starts_on, ends_on) VALUES
    (1, 5, 2, 'Fuerza de cuerpo completo', 'Mejorar la técnica y ganar fuerza con dos sesiones por semana.', '2026-12-01', '2026-12-30'),
    (2, 7, 3, 'Inicio en el gimnasio', 'Familiarizarse con los movimientos básicos y crear una rutina semanal.', '2026-12-01', '2026-12-14');

INSERT INTO routine_exercises (id, routine_id, exercise_id, iso_day_of_week, exercise_order, set_count, repetition_count, duration_seconds, rest_seconds) VALUES
    (1, 1, 1, 2, 1, 3, 10, NULL, 90),
    (2, 1, 2, 2, 2, 3, 12, NULL, 75),
    (3, 1, 5, 2, 3, 3, NULL, 30, 45),
    (4, 1, 3, 5, 1, 3, 10, NULL, 90),
    (5, 1, 4, 5, 2, 3, 12, NULL, 60),
    (6, 2, 6, 3, 1, 1, NULL, 480, 0),
    (7, 2, 4, 3, 2, 2, 10, NULL, 60);

INSERT INTO training_rules (id, code, title, instructions, display_order) VALUES
    (1, 'WARM_UP', 'Empieza con un calentamiento', 'Dedica de cinco a diez minutos a moverte a ritmo suave antes de tus series.', 1),
    (2, 'TECHNIQUE', 'Cuida la técnica', 'Elige una carga que te permita completar cada repetición con control. Pide al entrenador que revise tu ejecución si tienes dudas.', 2),
    (3, 'REST', 'Respeta el descanso entre series', 'Usa las pausas de tu rutina para recuperarte y mantener la calidad de las repeticiones.', 3),
    (4, 'HYDRATION', 'Ten agua a mano', 'Lleva tu botella y aprovecha los descansos para hidratarte.', 4);

UPDATE training_rules SET set_rest_seconds = 60, exercise_rest_seconds = 90 WHERE code = 'REST';

INSERT INTO nutrition_plans (id, client_id, nutritionist_id, title, guidance, allowed_foods, restricted_foods, starts_on, ends_on, status) VALUES
    (1, 5, 4, 'Hábitos para acompañar tu entrenamiento',
        'Planifica tus comidas con anticipación. Alterna frutas y vegetales de temporada y lleva agua al gimnasio. Registra qué horarios te resultan más cómodos y revísalos en la próxima consulta.',
        'Frutas de temporada, vegetales, legumbres y cereales integrales.',
        'Bebidas azucaradas y meriendas ultraprocesadas de consumo frecuente.',
        '2026-12-01', NULL, 'ACTIVE');

INSERT INTO slot_reservations (id, client_id, branch_id, reserved_for, starts_at, ends_at, status) VALUES
    (1, 5, 1, '2026-12-08', '18:30:00', '19:30:00', 'ATTENDED'),
    (2, 7, 2, '2026-12-10', '17:00:00', '18:00:00', 'BOOKED');

INSERT INTO staff_attendance (id, staff_id, branch_id, worked_on, checked_in_at, checked_out_at) VALUES
    (1, 2, 1, '2026-12-08', '2026-12-08 13:00:00-06:00', '2026-12-08 21:00:00-06:00'),
    (2, 3, 2, '2026-12-08', '2026-12-08 06:00:00-06:00', '2026-12-08 14:00:00-06:00'),
    (3, 4, 1, '2026-12-08', '2026-12-08 09:00:00-06:00', '2026-12-08 17:00:00-06:00');

INSERT INTO landing_config (config_key, config_value) VALUES
    ('gym_name', 'Vida Fitness'),
    ('hero_title', 'Tu espacio para entrenar'),
    ('hero_description', 'Entrena a tu ritmo en Escazú o Heredia. Nuestro equipo te acompaña desde tu primera sesión.'),
    ('about_title', 'Una comunidad que se mueve contigo'),
    ('about_description', 'Creamos Vida Fitness para que personas con distintos objetivos puedan entrenar en el mismo lugar, aprender juntas y celebrar sus avances.'),
    ('benefits', 'Entrenamiento guiado|Nuestro equipo te ayuda a empezar y mejorar tu técnica.;Cupos reservables|Elige con anticipación un horario en tu sede.;Seguimiento personal|Consulta tus rutinas y tus avances desde el portal.'),
    ('mission', 'Hacer del movimiento un hábito accesible y acompañarte en cada etapa.'),
    ('vision', 'Construir una comunidad que disfrute entrenar y cuide su bienestar a largo plazo.'),
    ('values', 'Respeto, constancia, inclusión y trabajo en equipo.'),
    ('team', 'Diego Solano Ruiz|Entrenador en Escazú|Te acompaña a ganar fuerza con una técnica sólida.;Valeria Rojas León|Entrenadora en Heredia|Te ayuda a encontrar una rutina que disfrutes.;Andrea Chaves Soto|Nutricionista|Te orienta para crear hábitos que acompañen tu entrenamiento.'),
    ('contact_email', 'hola@vidafitness.example'),
    ('instagram_url', 'https://www.instagram.com/'),
    ('facebook_url', 'https://www.facebook.com/'),
    ('plans_button_label', 'Ver planes'),
    ('branches_button_label', 'Sedes'),
    ('portal_button_label', 'Ir al portal del cliente'),
    ('demo_notice', 'Vida Fitness es un gimnasio ficticio de la demostración de AGDI.');

INSERT INTO feature_flags (flag_key, enabled) VALUES ('NUTRITION', FALSE);
