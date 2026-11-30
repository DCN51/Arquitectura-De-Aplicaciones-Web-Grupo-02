package pe.edu.upc.arquiwebgrupo02.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upc.arquiwebgrupo02.dtos.ChatRequestDTO;
import pe.edu.upc.arquiwebgrupo02.dtos.ChatResponseDTO;
import pe.edu.upc.arquiwebgrupo02.servicesinterfaces.IClaudeService;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private final IClaudeService claudeService;

    public ChatController(IClaudeService claudeService) {
        this.claudeService = claudeService;
    }

    @PostMapping
    @PreAuthorize("hasRole('PACIENTE')")
    public ResponseEntity<ChatResponseDTO> conversar(@RequestBody ChatRequestDTO request) {
        return ResponseEntity.ok(new ChatResponseDTO(claudeService.responder(request.getMensajes())));
    }
}
