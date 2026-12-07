package br.edu.simulado.service;

import br.edu.simulado.domain.Sala;
import br.edu.simulado.dto.Salas;
import br.edu.simulado.repository.SalaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SalaService {
    private final SalaRepository salas;

    public SalaService(SalaRepository salas) {
        this.salas = salas;
    }

    @Transactional
    public Salas.Resposta criar(Salas.Entrada dados) {
        Sala sala = new Sala(dados.nome(), dados.localizacao(), dados.capacidade(), dados.ativa());
        return Salas.Resposta.de(salas.save(sala));
    }

    public List<Salas.Resposta> listar() {
        return salas.findAll(Sort.by("id")).stream().map(Salas.Resposta::de).toList();
    }

    public Salas.Resposta buscar(Long id) {
        return salas.findById(id).map(Salas.Resposta::de).orElseThrow(SalaService::inexistente);
    }

    static ResponseStatusException inexistente() {
        return new ResponseStatusException(NOT_FOUND, "Sala não encontrada.");
    }
}
