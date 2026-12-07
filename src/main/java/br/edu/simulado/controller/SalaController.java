package br.edu.simulado.controller;

import br.edu.simulado.dto.Salas.*;
import br.edu.simulado.service.SalaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/salas")
public class SalaController {
    private final SalaService service;

    public SalaController(SalaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Resposta> criar(@Valid @RequestBody Entrada dados) {
        Resposta resposta = service.criar(dados);
        return ResponseEntity.created(URI.create("/salas/" + resposta.id())).body(resposta);
    }

    @GetMapping
    public List<Resposta> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public Resposta buscar(@PathVariable Long id) {
        return service.buscar(id);
    }
}
