package pe.edu.upc.arquiwebgrupo02.servicesimplements;

import tools.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import pe.edu.upc.arquiwebgrupo02.dtos.FraseDTO;
import pe.edu.upc.arquiwebgrupo02.servicesinterfaces.IFraseService;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class FraseServiceImplement implements IFraseService {
    private static final Logger log = LoggerFactory.getLogger(FraseServiceImplement.class);
    private static final String ZENQUOTES_URL = "https://zenquotes.io/api/quotes";
    private static final String MYMEMORY_URL = "https://api.mymemory.translated.net/get";
    private static final int CANTIDAD = 20;
    private static final Duration DURACION_CACHE = Duration.ofHours(12);
    private static final Duration ESPERA_REINTENTO = Duration.ofMinutes(5);

    private static final List<FraseDTO> POR_DEFECTO = List.of(
            new FraseDTO("Cada día es una nueva oportunidad para empezar de nuevo.", "Anónimo"),
            new FraseDTO("No tienes que controlar tus pensamientos, solo dejar de permitir que te controlen.", "Dan Millman"),
            new FraseDTO("La felicidad no es algo hecho. Proviene de tus propias acciones.", "Dalai Lama"),
            new FraseDTO("Pedir ayuda no es un signo de debilidad, sino de valentía.", "Anónimo"),
            new FraseDTO("Lo que niegas te somete; lo que aceptas te transforma.", "Carl Jung"),
            new FraseDTO("Sé amable contigo mismo; estás haciendo lo mejor que puedes.", "Anónimo"),
            new FraseDTO("El único modo de hacer un gran trabajo es amar lo que haces.", "Steve Jobs"),
            new FraseDTO("Un pequeño paso cada día también es avanzar.", "Anónimo"),
            new FraseDTO("Respira. Esto también pasará.", "Anónimo"),
            new FraseDTO("La mente es como el agua: cuando está en calma, todo se aclara.", "Prasad Mahes")
    );

    private final RestClient restClient;
    private final AtomicBoolean cargando = new AtomicBoolean(false);
    private volatile List<FraseDTO> cache;
    private volatile Instant expiraEn = Instant.EPOCH;
    private volatile Instant proximoIntento = Instant.EPOCH;

    public FraseServiceImplement() {
        this.restClient = RestClient.create();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void precargar() {
        cargarEnSegundoPlano();
    }

    @Override
    public List<FraseDTO> listar() {
        List<FraseDTO> actual = cache;
        if (actual != null && Instant.now().isBefore(expiraEn)) {
            return actual;
        }
        if (Instant.now().isAfter(proximoIntento)) {
            cargarEnSegundoPlano();
        }
        return actual != null ? actual : POR_DEFECTO;
    }

    private void cargarEnSegundoPlano() {
        if (!cargando.compareAndSet(false, true)) {
            return;
        }
        CompletableFuture.runAsync(() -> {
            try {
                List<FraseDTO> frases = obtenerYTraducir();
                cache = frases;
                expiraEn = Instant.now().plus(DURACION_CACHE);
                log.info("Frases cargadas en caché: {}", frases.size());
            } catch (Exception e) {
                proximoIntento = Instant.now().plus(ESPERA_REINTENTO);
                log.error("No se pudieron obtener las frases externas: {}", e.getMessage());
            } finally {
                cargando.set(false);
            }
        });
    }

    private List<FraseDTO> obtenerYTraducir() {
        JsonNode lote = restClient.get().uri(ZENQUOTES_URL).retrieve().body(JsonNode.class);
        if (lote == null || !lote.isArray() || lote.isEmpty()) {
            throw new IllegalStateException("ZenQuotes no devolvió frases");
        }
        List<FraseDTO> frases = new ArrayList<>();
        for (JsonNode item : lote) {
            if (frases.size() >= CANTIDAD) {
                break;
            }
            String texto = item.path("q").asString("");
            if (texto.isBlank()) {
                continue;
            }
            frases.add(new FraseDTO(traducir(texto), item.path("a").asString("Anónimo")));
        }
        if (frases.isEmpty()) {
            throw new IllegalStateException("ZenQuotes no devolvió frases válidas");
        }
        return List.copyOf(frases);
    }

    private String traducir(String texto) {
        URI uri = UriComponentsBuilder.fromUriString(MYMEMORY_URL)
                .queryParam("q", texto)
                .queryParam("langpair", "en|es")
                .encode()
                .build()
                .toUri();
        JsonNode respuesta = restClient.get().uri(uri).retrieve().body(JsonNode.class);
        if (respuesta == null || respuesta.path("responseStatus").asInt(0) != 200) {
            throw new IllegalStateException("MyMemory no pudo traducir la frase");
        }
        String traducido = respuesta.path("responseData").path("translatedText").asString("");
        if (traducido.isBlank()) {
            throw new IllegalStateException("MyMemory devolvió una traducción vacía");
        }
        return traducido;
    }
}
