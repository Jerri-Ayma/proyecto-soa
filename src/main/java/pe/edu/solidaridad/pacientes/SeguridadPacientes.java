package pe.edu.solidaridad.pacientes;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SeguridadPacientes {

    @Bean
    SecurityFilterChain acceso(HttpSecurity http) {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sesiones -> sesiones.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(reglas -> reglas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/pacientes/{id}").hasAuthority("SCOPE_admin")
                        .requestMatchers(HttpMethod.GET, "/api/v1/pacientes").hasAnyAuthority("SCOPE_admin", "SCOPE_recepcion")
                        .requestMatchers(HttpMethod.GET, "/api/v1/pacientes/{id}").hasAnyAuthority("SCOPE_admin", "SCOPE_recepcion", "SCOPE_medico")
                        .requestMatchers(HttpMethod.GET, "/api/v1/pacientes/buscar").hasAnyAuthority("SCOPE_admin", "SCOPE_recepcion", "SCOPE_medico")
                        .requestMatchers(HttpMethod.GET, "/api/v1/pacientes", "/api/v1/pacientes/**")
                                .hasAnyAuthority("SCOPE_recepcion", "SCOPE_medico")
                        .requestMatchers("/api/v1/pacientes", "/api/v1/pacientes/**")
                                .hasAuthority("SCOPE_recepcion")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }
}
