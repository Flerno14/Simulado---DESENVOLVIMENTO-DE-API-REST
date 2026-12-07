package br.edu.simulado.repository;

import br.edu.simulado.domain.Sala;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;

public interface SalaRepository extends JpaRepository<Sala, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sala s where s.id = :id")
    Optional<Sala> buscarParaReserva(Long id);
}
