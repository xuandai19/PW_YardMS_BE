-- Remove the legacy fixed-password bootstrap account only when it still uses one
-- of the known seed hashes. A password changed by an operator is preserved.
DELETE FROM user_roles
WHERE user_id = '20000000-0000-0000-0000-000000000001';

DELETE FROM users
WHERE id = '20000000-0000-0000-0000-000000000001'
  AND username = 'admin'
  AND password_hash IN (
      '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
      '$2a$10$I.sIVmE7jTicSZS5tB0EN.LThWgTP6g7aLmE/9VNsoo.2aSs.k7su'
  );
