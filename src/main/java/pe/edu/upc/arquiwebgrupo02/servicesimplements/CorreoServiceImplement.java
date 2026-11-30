package pe.edu.upc.arquiwebgrupo02.servicesimplements;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import pe.edu.upc.arquiwebgrupo02.servicesinterfaces.ICorreoService;

import java.util.List;
import java.util.Map;

@Service
public class CorreoServiceImplement implements ICorreoService {
    private static final Logger log = LoggerFactory.getLogger(CorreoServiceImplement.class);
    private static final String BREVO_URL = "https://api.brevo.com/v3/smtp/email";

    private final RestClient restClient;
    private final String apiKey;
    private final String remitente;

    public CorreoServiceImplement(@Value("${brevo.api-key:}") String apiKey,
                                  @Value("${mail.sender:}") String remitente) {
        this.restClient = RestClient.create();
        this.apiKey = apiKey;
        this.remitente = remitente;
    }

    @Override
    public void enviar(List<String> destinatarios, String asunto, String contenidoHtml) {
        if (apiKey == null || apiKey.isBlank() || remitente == null || remitente.isBlank()) {
            log.error("No se envió el correo: BREVO_API_KEY o MAIL_SENDER no están configuradas");
            return;
        }
        for (String destinatario : destinatarios) {
            try {
                Map<String, Object> cuerpo = Map.of(
                        "sender", Map.of("email", remitente),
                        "to", List.of(Map.of("email", destinatario)),
                        "subject", asunto,
                        "htmlContent", contenidoHtml
                );
                String respuesta = restClient.post()
                        .uri(BREVO_URL)
                        .header("api-key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .body(cuerpo)
                        .retrieve()
                        .body(String.class);
                log.info("Correo enviado a Brevo para {}: {}", destinatario, respuesta);
            } catch (Exception e) {
                log.error("Error al enviar el correo a {} con Brevo: {}", destinatario, e.getMessage());
            }
        }
    }
}
