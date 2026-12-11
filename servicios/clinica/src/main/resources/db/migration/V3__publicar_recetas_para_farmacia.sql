CREATE VIEW clinica.recetas_para_farmacia AS
SELECT r.id AS receta_id, p.nombres || ' ' || p.apellidos AS paciente, p.dni,
       r.medico, r.emitida_en, m.posicion, m.nombre, m.dosis, m.frecuencia, m.duracion
FROM clinica.recetas r
JOIN clinica.consultas c ON c.id = r.consulta_id
JOIN public.pacientes p ON p.id = c.paciente_id
JOIN clinica.receta_medicamentos m ON m.receta_id = r.id;
