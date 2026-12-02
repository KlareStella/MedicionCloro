package cl.duoc.cloro.mediciones;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MsMedicionesApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsMedicionesApplication.class, args);
    }
}
