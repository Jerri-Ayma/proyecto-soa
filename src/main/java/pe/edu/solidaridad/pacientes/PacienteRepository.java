package pe.edu.solidaridad.pacientes;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PacienteRepository extends JpaRepository<Paciente, Long> {

    Optional<Paciente> findByDni(String dni);
}
