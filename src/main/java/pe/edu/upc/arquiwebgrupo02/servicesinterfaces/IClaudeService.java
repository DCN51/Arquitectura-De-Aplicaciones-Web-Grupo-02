package pe.edu.upc.arquiwebgrupo02.servicesinterfaces;

import pe.edu.upc.arquiwebgrupo02.dtos.MensajeDTO;

import java.util.List;

public interface IClaudeService {
    String responder(List<MensajeDTO> mensajes);
}
