CREATE TABLE autenticacion.sesiones (
    id UUID PRIMARY KEY,
    usuario VARCHAR(40) NOT NULL REFERENCES autenticacion.usuarios(usuario) ON DELETE CASCADE,
    renovacion_hash VARCHAR(64) NOT NULL UNIQUE,
    vence_en TIMESTAMPTZ NOT NULL
);

CREATE INDEX sesiones_usuario_idx ON autenticacion.sesiones (usuario);
CREATE INDEX sesiones_vence_idx ON autenticacion.sesiones (vence_en);
