package pe.edu.solidaridad.pacientes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "pacientes")
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 8)
    private String dni;

    @Column(nullable = false, length = 100)
    private String nombres;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @Column(length = 25)
    private String telefono;

    @Column(length = 254)
    private String correo;

    @Column(length = 200)
    private String direccion;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(updatable = false)
    private Instant registroIniciadoEn;

    protected Paciente() {
    }

    Paciente(NuevoPaciente solicitud, Instant registroIniciadoEn) {
        actualizar(solicitud);
        this.registroIniciadoEn = registroIniciadoEn;
    }

    void actualizar(NuevoPaciente solicitud) {
        dni = solicitud.dni();
        nombres = solicitud.nombres().strip();
        apellidos = solicitud.apellidos().strip();
        telefono = solicitud.telefono();
        correo = solicitud.correo();
        direccion = solicitud.direccion();
    }

    void desactivar() {
        activo = false;
    }

    boolean estaActivo() {
        return activo;
    }

    PacienteRespuesta aRespuesta() {
        return new PacienteRespuesta(id, dni, nombres, apellidos, telefono, correo, direccion, activo);
    }
}
