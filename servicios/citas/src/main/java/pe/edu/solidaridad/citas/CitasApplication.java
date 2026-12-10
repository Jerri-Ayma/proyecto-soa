package pe.edu.solidaridad.citas;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CitasApplication {

    public static void main(String[] args) {
        SpringApplication.run(CitasApplication.class, args);
    }

    @Bean
    Clock relojAgenda() {
        return Clock.system(ZoneId.of("America/Lima"));
    }
}
