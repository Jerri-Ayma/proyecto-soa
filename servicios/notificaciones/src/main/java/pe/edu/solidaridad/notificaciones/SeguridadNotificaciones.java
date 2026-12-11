package pe.edu.solidaridad.notificaciones;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SeguridadNotificaciones {

    @Bean
    SecurityFilterChain acceso(HttpSecurity http) {
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(sesiones -> sesiones.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(reglas -> reglas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/notificaciones/correos").hasAuthority("SCOPE_admin")
                        .requestMatchers(HttpMethod.GET, "/api/v1/notificaciones/farmacia").hasAuthority("SCOPE_farmacia")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }
}
