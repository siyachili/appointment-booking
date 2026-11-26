-- Sample branches for the demo. Addresses are illustrative only.
INSERT INTO branch (code, name, address, city, slot_duration_minutes)
VALUES ('CPT-CBD', 'Cape Town CBD', '10 Adderley Street', 'Cape Town', 30),
       ('STB-001', 'Stellenbosch', '5 Plein Street', 'Stellenbosch', 30),
       ('JHB-SAN', 'Sandton City', 'Sandton City Mall, Rivonia Road', 'Johannesburg', 30),
       ('PTA-MEN', 'Menlyn', 'Menlyn Park Shopping Centre', 'Pretoria', 30),
       ('DBN-GTW', 'Gateway', 'Gateway Theatre of Shopping, Umhlanga', 'Durban', 30);

-- Monday to Friday 08:00 - 17:00
INSERT INTO branch_opening_hours (branch_id, day_of_week, open_time, close_time)
SELECT b.id, d.day, TIME '08:00', TIME '17:00'
FROM branch b
         CROSS JOIN generate_series(1, 5) AS d(day);

-- Saturday 08:00 - 13:00 (Sunday closed: no row)
INSERT INTO branch_opening_hours (branch_id, day_of_week, open_time, close_time)
SELECT b.id, 6, TIME '08:00', TIME '13:00'
FROM branch b;
