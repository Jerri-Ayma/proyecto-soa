package pe.edu.solidaridad.caja;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record NuevaAnulacion(@NotBlank @Size(max = 250) String motivo) {}
