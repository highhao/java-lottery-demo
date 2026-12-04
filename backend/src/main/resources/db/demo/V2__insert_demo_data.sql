INSERT INTO campaign (id, name, active, owner_username, no_prize_probability, max_draws_per_user)
VALUES (1, 'Demo lucky wheel', true, 'player', 1000, 20);
INSERT INTO prize (id, campaign_id, name, weight, stock)
VALUES (1, 1, 'Coupon', 4500, 100), (2, 1, 'Gift', 2700, 40), (3, 1, 'Grand prize', 1800, 10);
SELECT setval(pg_get_serial_sequence('prize', 'id'), 3, true);
