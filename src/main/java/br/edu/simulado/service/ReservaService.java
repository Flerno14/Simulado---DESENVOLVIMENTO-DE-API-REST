package br.edu.simulado.service;

import br.edu.simulado.domain.*;
import br.edu.simulado.dto.Reservas.*;
import br.edu.simulado.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReservaService {
    private final ReservaRepository reservas;
    private final SalaRepository salas;

    public ReservaService(ReservaRepository reservas, SalaRepository salas) {
        this.reservas = reservas;
        this.salas = salas;
    }

    public List<Resposta<SalaBreve>> listar(Long salaId, StatusReserva status) {
        return reservas.filtrar(salaId, status).stream().map(Resposta::resumida).toList();
    }

    public Resposta<SalaDetalhada> buscar(Long id) {
        return reservas.findById(id).map(Resposta::detalhada).orElseThrow(ReservaService::inexistente);
    }

    @Transactional
    public Resposta<SalaDetalhada> criar(Entrada dados) {
        return salvar(new Reserva(), dados);
    }

    @Transactional
    public Resposta<SalaDetalhada> atualizar(Long id, Entrada dados) {
        return salvar(paraAlteracao(id), dados);
    }

    private Resposta<SalaDetalhada> salvar(Reserva reserva, Entrada dados) {
        LocalDateTime inicio = dados.dataHoraInicio().truncatedTo(ChronoUnit.MICROS);
        LocalDateTime fim = dados.dataHoraFim().truncatedTo(ChronoUnit.MICROS);
        if (!inicio.isBefore(fim)) {
            throw new ResponseStatusException(BAD_REQUEST, "O início deve ser anterior ao término.");
        }

        // Serializa agendamentos na mesma sala antes de consultar os períodos ocupados.
        Sala sala = salas.buscarParaReserva(dados.salaId()).orElseThrow(SalaService::inexistente);
        if (!sala.getAtiva()) {
            throw new ResponseStatusException(CONFLICT, "Sala inativa para reservas.");
        }
        if (dados.quantidadeParticipantes() > sala.getCapacidade()) {
            throw new ResponseStatusException(UNPROCESSABLE_ENTITY, "Quantidade de participantes excede a capacidade.");
        }
        if (reserva.getStatus() == StatusReserva.AGENDADA &&
                reservas.temConflito(sala.getId(), reserva.getId(), inicio, fim)) {
            throw new ResponseStatusException(CONFLICT, "Já existe uma reserva agendada para esse período.");
        }

        reserva.atualizar(dados.responsavel(), dados.emailResponsavel(), dados.quantidadeParticipantes(),
                inicio, fim, dados.finalidade(), sala);
        return Resposta.detalhada(reservas.save(reserva));
    }

    @Transactional
    public Cancelamento cancelar(Long id) {
        Reserva reserva = paraAlteracao(id);
        if (reserva.getStatus() != StatusReserva.AGENDADA) {
            throw new ResponseStatusException(CONFLICT, "Cancelamento incompatível com o status " + reserva.getStatus() + ".");
        }
        reserva.cancelar();
        return new Cancelamento(reserva.getId(), reserva.getResponsavel(), reserva.getStatus());
    }

    private Reserva paraAlteracao(Long id) {
        return reservas.buscarParaAlteracao(id).orElseThrow(ReservaService::inexistente);
    }

    private static ResponseStatusException inexistente() {
        return new ResponseStatusException(NOT_FOUND, "Reserva não encontrada.");
    }
}
