package pe.edu.solidaridad.pacientes;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface PacienteRepository extends JpaRepository<Paciente, Long> {

    Optional<Paciente> findByDni(String dni);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Paciente p where p.id = :id")
    Optional<Paciente> bloquear(@Param("id") long id);

    @Query(value = "SELECT public.paciente_tiene_vinculos(:id)", nativeQuery = true)
    boolean tieneVinculos(@Param("id") long id);
}
