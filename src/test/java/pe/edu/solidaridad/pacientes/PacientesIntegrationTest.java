package pe.edu.solidaridad.pacientes;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(authorities = "SCOPE_recepcion")
@Import(PacientesIntegrationTest.BaseDePruebas.class)
class PacientesIntegrationTest {

    private static final String RUTA = "/api/v1/pacientes";

    @Autowired
    private MockMvc api;

    @Autowired
    private JdbcTemplate sql;

    @Test
    void registraUnPacienteYLoRecuperaPorDniYPorId() throws Exception {
        var alta = api.perform(post(RUTA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paciente("01010101")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dni").value("01010101"))
                .andReturn();

        String ubicacion = alta.getResponse().getHeader("Location");
        assertThat(ubicacion).matches(RUTA + "/[1-9][0-9]*");

        api.perform(get(ubicacion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dni").value("01010101"));

        api.perform(get(RUTA + "/buscar").param("dni", "01010101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombres").value("Ana"));

        assertThat(sql.queryForObject(
                "SELECT COUNT(*) FROM pacientes WHERE dni = ?", Long.class, "01010101"))
                .isEqualTo(1L);
    }

    @Test
    void devuelveConflictoAlRegistrarElMismoDni() throws Exception {
        api.perform(post(RUTA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paciente("02020202")))
                .andExpect(status().isCreated());

        api.perform(post(RUTA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paciente("02020202")))
                .andExpect(status().isConflict());

        assertThat(sql.queryForObject(
                "SELECT COUNT(*) FROM pacientes WHERE dni = ?", Long.class, "02020202"))
                .isEqualTo(1L);
    }

    @Test
    void validaElDniAlRegistrarYAlBuscar() throws Exception {
        api.perform(post(RUTA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paciente("123")))
                .andExpect(status().isBadRequest());

        api.perform(get(RUTA + "/buscar").param("dni", "123"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void devuelveNoEncontradoCuandoElDniNoExiste() throws Exception {
        api.perform(get(RUTA + "/buscar").param("dni", "99999999"))
                .andExpect(status().isNotFound());
    }

    private static String paciente(String dni) {
        return """
                {"dni":"%s","nombres":"Ana","apellidos":"Demo","correo":"ana@example.test"}
                """.formatted(dni);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class BaseDePruebas {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgresDePruebas() {
            return new PostgreSQLContainer("postgres:17");
        }
    }
}
