-- Development-only demo accounts (password: dom1no-dev). Loaded only with the `dev` profile.
INSERT INTO players (player_id, username, password_hash)
VALUES ('00000000-0000-4000-8000-000000000001', 'PLAYER1', '{bcrypt}$2a$10$lMJ4zdAPb7ApJVqIEFKTlewnvFNC/pLRKwL17gEVE3cLYBx1Zykva'),
       ('00000000-0000-4000-8000-000000000002', 'PLAYER2', '{bcrypt}$2a$10$lMJ4zdAPb7ApJVqIEFKTlewnvFNC/pLRKwL17gEVE3cLYBx1Zykva')
ON CONFLICT (username) DO NOTHING;
