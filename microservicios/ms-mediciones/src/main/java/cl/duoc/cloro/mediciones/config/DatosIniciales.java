package cl.duoc.cloro.mediciones.config;

import cl.duoc.cloro.mediciones.model.Medicion;
import cl.duoc.cloro.mediciones.model.Punto;
import cl.duoc.cloro.mediciones.repository.MedicionRepository;
import cl.duoc.cloro.mediciones.repository.PuntoRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Carga los 9 puntos de medición (3 granjas x 3 ubicaciones) y simula un sensor
 * que registra una medición nueva cada 5 minutos.
 */
@Component
public class DatosIniciales {

    private static final String[] GRANJAS = {"Granja Los Aromos", "Granja El Roble", "Granja Santa Marta"};
    private static final String[] UBICACIONES = {"Galpón 1", "Galpón 2", "Estanque principal"};
    private static final double[] BASE = {0.9, 0.4, 1.1, 0.28, 0.85, 1.0, 1.9, 0.8, 1.2};
    private static final long CINCO_MIN = 5 * 60_000L;

    private final PuntoRepository puntos;
    private final MedicionRepository mediciones;

    public DatosIniciales(PuntoRepository puntos, MedicionRepository mediciones) {
        this.puntos = puntos;
        this.mediciones = mediciones;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void sembrar() {
        if (puntos.count() == 0) {
            for (int gi = 0; gi < GRANJAS.length; gi++) {
                for (int ui = 0; ui < UBICACIONES.length; ui++) {
                    int id = gi * 3 + ui + 1;
                    puntos.save(new Punto(id, GRANJAS[gi], UBICACIONES[ui], String.format("PM-%02d", id)));
                }
            }
        }
        if (mediciones.count() == 0) {
            long minuto = System.currentTimeMillis() / 60_000L * 60_000L;
            for (int i = 0; i < 24; i++) {
                registrarTodos(minuto - i * 3_600_000L);
            }
        }
    }

    @Scheduled(fixedRate = CINCO_MIN, initialDelay = CINCO_MIN)
    public void nuevaLectura() {
        registrarTodos(System.currentTimeMillis() / 60_000L * 60_000L);
    }

    private void registrarTodos(long ts) {
        for (Punto p : puntos.findAll()) {
            if (mediciones.existsByPuntoIdAndTimestamp(p.getId(), ts)) continue;
            Random rnd = new Random(p.getId() * 7919L + ts / CINCO_MIN);
            double ruido = (rnd.nextDouble() - 0.5) * 0.5;
            double base = BASE[(p.getId() - 1) % BASE.length];
            double nivel = Math.max(0.0, Math.round((base + ruido) * 100) / 100.0);
            mediciones.save(new Medicion(p.getId(), nivel, ts));
        }
    }
}
