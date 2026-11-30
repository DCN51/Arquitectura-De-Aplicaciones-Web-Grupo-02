package pe.edu.upc.arquiwebgrupo02.servicesinterfaces;

import java.util.List;

public interface ICorreoService {
    void enviar(List<String> destinatarios, String asunto, String contenidoHtml);
}
