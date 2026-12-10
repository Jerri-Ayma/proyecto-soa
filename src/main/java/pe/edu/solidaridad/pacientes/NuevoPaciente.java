package pe.edu.solidaridad.pacientes;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NuevoPaciente(
        @NotBlank @Pattern(regexp = "[0-9]{8}") String dni,
        @NotBlank @Size(max = 100) String nombres,
        @NotBlank @Size(max = 100) String apellidos,
        @Size(max = 25) String telefono,
        @Email @Size(max = 254) String correo,
        @Size(max = 200) String direccion
) {
}
