package pe.edu.solidaridad.gateway;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SeguridadGateway {

    @Bean
    SecurityFilterChain acceso(HttpSecurity http) {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sesiones -> sesiones.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(reglas -> reglas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/me").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/logout").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/encuestas/satisfaccion").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/monitoreo").hasAuthority("SCOPE_admin")
                        .requestMatchers(HttpMethod.GET, "/api/v1/procesos/citas/{id}", "/api/v1/procesos/pacientes/{id}",
                                "/api/v1/procesos/comprobantes/{id}")
                                .hasAuthority("SCOPE_admin")
                        .requestMatchers("/api/v1/usuarios", "/api/v1/usuarios/**").hasAuthority("SCOPE_admin")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reportes/citas", "/api/v1/reportes/citas/desglose", "/api/v1/reportes/admision")
                                .hasAuthority("SCOPE_admin")
                        .requestMatchers("/api/v1/historias/**").hasAuthority("SCOPE_medico")
                        .requestMatchers("/api/v1/laboratorio/**").hasAuthority("SCOPE_laboratorio")
                        .requestMatchers("/api/v1/farmacia/**").hasAuthority("SCOPE_farmacia")
                        .requestMatchers("/api/v1/caja/**").hasAuthority("SCOPE_caja")
                        .requestMatchers(HttpMethod.GET, "/api/v1/notificaciones/correos").hasAuthority("SCOPE_admin")
                        .requestMatchers(HttpMethod.GET, "/api/v1/notificaciones/farmacia").hasAuthority("SCOPE_farmacia")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/pacientes/{id}").hasAuthority("SCOPE_admin")
                        .requestMatchers(HttpMethod.GET, "/api/v1/pacientes").hasAnyAuthority("SCOPE_admin", "SCOPE_recepcion")
                        .requestMatchers(HttpMethod.GET, "/api/v1/pacientes/{id}").hasAnyAuthority("SCOPE_admin", "SCOPE_recepcion", "SCOPE_medico")
                        .requestMatchers(HttpMethod.GET, "/api/v1/pacientes/buscar").hasAnyAuthority("SCOPE_admin", "SCOPE_recepcion", "SCOPE_medico")
                        .requestMatchers(HttpMethod.GET, "/api/v1/citas").hasAuthority("SCOPE_recepcion")
                        .requestMatchers(HttpMethod.GET, "/api/v1/pacientes", "/api/v1/pacientes/**",
                                "/api/v1/citas", "/api/v1/citas/**", "/api/v1/especialidades")
                                .hasAnyAuthority("SCOPE_recepcion", "SCOPE_medico")
                        .requestMatchers("/api/v1/pacientes", "/api/v1/pacientes/**",
                                "/api/v1/citas", "/api/v1/citas/**", "/api/v1/especialidades")
                                .hasAuthority("SCOPE_recepcion")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }
}
