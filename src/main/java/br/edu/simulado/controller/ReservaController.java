package br.edu.simulado.controller;

import br.edu.simulado.dto.Reservas.*;
import br.edu.simulado.service.ReservaService;
import br.edu.simulado.domain.StatusReserva;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/reservas")
public class ReservaController {
    private final ReservaService service;

    public ReservaController(ReservaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Resposta<SalaDetalhada>> criar(@Valid @RequestBody Entrada dados) {
        Resposta<SalaDetalhada> resposta = service.criar(dados);
        return ResponseEntity.created(URI.create("/reservas/" + resposta.id())).body(resposta);
    }

    @GetMapping
    public List<Resposta<SalaBreve>> listar(@RequestParam(required = false) Long salaId,
                                             @RequestParam(required = false) StatusReserva status) {
        return service.listar(salaId, status);
    }

    @GetMapping("/{id}")
    public Resposta<SalaDetalhada> buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PutMapping("/{id}")
    public Resposta<SalaDetalhada> atualizar(@PathVariable Long id, @Valid @RequestBody Entrada dados) {
        return service.atualizar(id, dados);
    }

    @PatchMapping("/{id}/cancelamento")
    public Cancelamento cancelar(@PathVariable Long id) {
        return service.cancelar(id);
    }
}
