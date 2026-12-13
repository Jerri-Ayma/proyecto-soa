package pe.edu.solidaridad.citas;

import javax.sql.DataSource;
import org.flowable.common.engine.impl.history.HistoryLevel;
import org.flowable.spring.ProcessEngineFactoryBean;
import org.flowable.spring.SpringProcessEngineConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@EnableScheduling
class ConfiguracionBpm {
    @Bean
    @DependsOn("flywayInitializer")
    SpringProcessEngineConfiguration configuracionMotor(DataSource dataSource, PlatformTransactionManager transacciones) {
        var configuracion = new SpringProcessEngineConfiguration();
        configuracion.setDataSource(dataSource);
        configuracion.setTransactionManager(transacciones);
        configuracion.setDatabaseSchema("bpm");
        configuracion.setDatabaseSchemaUpdate("true");
        configuracion.setHistoryLevel(HistoryLevel.AUDIT);
        configuracion.setDisableIdmEngine(true);
        configuracion.setDisableEventRegistry(true);
        configuracion.setAsyncExecutorActivate(false);
        configuracion.setDeploymentResources(new Resource[]{
                new ClassPathResource("procesos/atencion-medica.bpmn20.xml"),
                new ClassPathResource("procesos/registro-de-pacientes.bpmn20.xml"),
                new ClassPathResource("procesos/facturacion-de-citas.bpmn20.xml"),
                new ClassPathResource("procesos/solicitudes-de-registro.bpmn20.xml")
        });
        configuracion.setDeploymentMode("single-resource");
        return configuracion;
    }

    @Bean
    ProcessEngineFactoryBean motorBpm(SpringProcessEngineConfiguration configuracionMotor) {
        var fabrica = new ProcessEngineFactoryBean();
        fabrica.setProcessEngineConfiguration(configuracionMotor);
        return fabrica;
    }
}
