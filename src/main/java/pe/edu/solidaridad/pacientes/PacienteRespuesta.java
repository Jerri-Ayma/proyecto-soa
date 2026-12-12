package pe.edu.solidaridad.pacientes;

public record PacienteRespuesta(
        Long id,
        String dni,
        String nombres,
        String apellidos,
        String telefono,
        String correo,
        String direccion,
        boolean activo
) {
}
