package pe.edu.solidaridad.gateway;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
class FiltroMonitoreo extends OncePerRequestFilter {
    private final MedicionesGateway mediciones;

    FiltroMonitoreo(MedicionesGateway mediciones) {
        this.mediciones = mediciones;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest peticion) {
        return !peticion.getRequestURI().startsWith("/api/v1/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        long inicio = System.nanoTime();
        int codigo = 500;
        try {
            cadena.doFilter(peticion, respuesta);
            codigo = respuesta.getStatus();
        } finally {
            String ruta = peticion.getRequestURI();
            if (!"/api/v1/monitoreo".equals(ruta) || codigo >= 400) {
                mediciones.registrar(ServicioGateway.paraRuta(ruta), codigo, System.nanoTime() - inicio, Instant.now());
            }
        }
    }
}
