-- 03: Roles configurables con permisos por módulo.
-- Reemplaza la columna fija app_users.role ('ADMIN' / 'LIBRARIAN') por una tabla de roles.
-- Ejecutar una sola vez en el SQL Editor de Supabase, después de 01_schema.sql y 02_seed.sql.

BEGIN;

CREATE TABLE roles (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL UNIQUE,
    description VARCHAR(200),
    -- El rol de sistema (Administrador) no se puede borrar ni perder permisos,
    -- para que siempre exista alguien que pueda administrar usuarios.
    system_role BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE role_permissions (
    role_id    BIGINT      NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission VARCHAR(30) NOT NULL
               CHECK (permission IN ('BOOKS', 'MEMBERS', 'LOANS', 'REPORTS', 'USERS')),
    PRIMARY KEY (role_id, permission)
);

INSERT INTO roles (name, description, system_role) VALUES
  ('Administrador', 'Acceso completo, incluida la gestión de usuarios y roles', TRUE),
  ('Bibliotecario', 'Atiende el catálogo, los socios, los préstamos y las devoluciones', FALSE);

INSERT INTO role_permissions (role_id, permission)
SELECT r.id, p.permission
FROM roles r
CROSS JOIN (VALUES ('BOOKS'), ('MEMBERS'), ('LOANS'), ('REPORTS'), ('USERS')) AS p(permission)
WHERE r.name = 'Administrador';

INSERT INTO role_permissions (role_id, permission)
SELECT r.id, p.permission
FROM roles r
CROSS JOIN (VALUES ('BOOKS'), ('MEMBERS'), ('LOANS')) AS p(permission)
WHERE r.name = 'Bibliotecario';

-- Pasar los usuarios existentes al nuevo esquema.
ALTER TABLE app_users ADD COLUMN role_id BIGINT REFERENCES roles(id);

UPDATE app_users u
SET role_id = r.id
FROM roles r
WHERE r.name = CASE u.role WHEN 'ADMIN' THEN 'Administrador' ELSE 'Bibliotecario' END;

ALTER TABLE app_users ALTER COLUMN role_id SET NOT NULL;
ALTER TABLE app_users DROP COLUMN role;

ALTER TABLE roles            ENABLE ROW LEVEL SECURITY;
ALTER TABLE role_permissions ENABLE ROW LEVEL SECURITY;

COMMIT;
