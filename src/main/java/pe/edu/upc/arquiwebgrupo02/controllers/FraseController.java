package pe.edu.upc.arquiwebgrupo02.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upc.arquiwebgrupo02.dtos.FraseDTO;
import pe.edu.upc.arquiwebgrupo02.servicesinterfaces.IFraseService;

import java.util.List;

@RestController
@RequestMapping("/api/frases")
public class FraseController {
    private final IFraseService fraseService;

    public FraseController(IFraseService fraseService) {
        this.fraseService = fraseService;
    }

    @GetMapping
    @PreAuthorize("hasRole('PACIENTE')")
    public ResponseEntity<List<FraseDTO>> listar() {
        return ResponseEntity.ok(fraseService.listar());
    }
}
