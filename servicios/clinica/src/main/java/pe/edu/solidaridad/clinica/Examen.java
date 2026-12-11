package pe.edu.solidaridad.clinica;

import java.time.OffsetDateTime;

record Examen(long id, String nombre, String solicitadoPor, OffsetDateTime solicitadoEn,
              String resultado, String registradoPor, OffsetDateTime registradoEn) {}
