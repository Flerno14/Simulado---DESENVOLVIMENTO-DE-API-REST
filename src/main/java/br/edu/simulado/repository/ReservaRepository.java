package br.edu.simulado.repository;

import br.edu.simulado.domain.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.time.LocalDateTime;
import java.util.*;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reserva r where r.id = :id")
    Optional<Reserva> buscarParaAlteracao(Long id);

    @Query("""
            select r from Reserva r join fetch r.sala
            where (:salaId is null or r.sala.id = :salaId)
              and (:status is null or r.status = :status)
            order by r.id
            """)
    List<Reserva> filtrar(Long salaId, StatusReserva status);

    @Query("""
            select count(r) > 0 from Reserva r
            where r.sala.id = :salaId and r.status = AGENDADA
              and (:idAtual is null or r.id <> :idAtual)
              and r.dataHoraInicio < :fim and r.dataHoraFim > :inicio
            """)
    boolean temConflito(Long salaId, Long idAtual, LocalDateTime inicio, LocalDateTime fim);
}
