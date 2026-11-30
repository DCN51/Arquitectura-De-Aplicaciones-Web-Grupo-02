package pe.edu.upc.arquiwebgrupo02.dtos;

import java.util.List;

public class ChatRequestDTO {
    private List<MensajeDTO> mensajes;

    public ChatRequestDTO() {
    }

    public List<MensajeDTO> getMensajes() {
        return mensajes;
    }

    public void setMensajes(List<MensajeDTO> mensajes) {
        this.mensajes = mensajes;
    }
}
