-- OPTIONAL sample data. Run AFTER the services have started once (so auth-service has seeded users 1,2,3)
-- and only if the tables are still empty:   psql -U postgres -f database/data.sql
-- (user ids: admin=1, john=2, priya=3 as seeded by auth-service; meter-service also seeds meters
--  itself when its table is empty, so you normally do NOT need this file.)

\connect gridpulse_meter
INSERT INTO meters (user_id, location, status) VALUES
 (2, 'Residence - Block A, Vijayawada',   'ACTIVE'),
 (2, 'Residence - Block B, Vijayawada',   'ACTIVE'),
 (3, 'Industrial Unit - Plant 1, Guntur', 'ACTIVE'),
 (3, 'Industrial Unit - Plant 2, Guntur', 'INACTIVE'),
 (2, 'Office - Benz Circle, Vijayawada',  'FAULTY');

\connect gridpulse_usage
INSERT INTO meter_usage (meter_id, consumption_units, "timestamp") VALUES
 (1, 12.4,  '2026-11-27 08:00:00'), (1, 15.1,  '2026-11-27 09:00:00'),
 (1, 22.8,  '2026-11-27 10:00:00'), (2, 9.6,   '2026-11-27 08:00:00'),
 (3, 310.5, '2026-11-27 08:00:00'), (3, 455.2, '2026-11-27 09:00:00'),
 (3, 530.9, '2026-11-27 10:00:00');

\connect gridpulse_alert
INSERT INTO alerts (meter_id, threshold_value, alert_status, triggered_value, triggered_at) VALUES
 (1, 50.0,  'ACTIVE',    NULL,  NULL),
 (2, 40.0,  'ACTIVE',    NULL,  NULL),
 (3, 500.0, 'TRIGGERED', 530.9, '2026-11-27 10:00:00');
