package br.edu.simulado.dto;

import br.edu.simulado.domain.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public final class Reservas {
    private Reservas() {}

    public record Entrada(@NotBlank String responsavel, @NotBlank @Email String emailResponsavel,
                          @NotNull @Positive Integer quantidadeParticipantes,
                          @NotNull LocalDateTime dataHoraInicio, @NotNull LocalDateTime dataHoraFim,
                          @NotBlank String finalidade, @NotNull Long salaId) {}

    public record SalaBreve(Long id, String nome) {}
    public record SalaDetalhada(Long id, String nome, String localizacao) {}

    public record Resposta<S>(Long id, String responsavel, String emailResponsavel, int quantidadeParticipantes,
                              LocalDateTime dataHoraInicio, LocalDateTime dataHoraFim, String finalidade,
                              StatusReserva status, S sala) {
        private static <S> Resposta<S> de(Reserva r, S sala) {
            return new Resposta<>(r.getId(), r.getResponsavel(), r.getEmailResponsavel(), r.getQuantidadeParticipantes(),
                    r.getDataHoraInicio(), r.getDataHoraFim(), r.getFinalidade(), r.getStatus(), sala);
        }

        public static Resposta<SalaBreve> resumida(Reserva r) {
            Sala sala = r.getSala();
            return de(r, new SalaBreve(sala.getId(), sala.getNome()));
        }

        public static Resposta<SalaDetalhada> detalhada(Reserva r) {
            Sala sala = r.getSala();
            return de(r, new SalaDetalhada(sala.getId(), sala.getNome(), sala.getLocalizacao()));
        }
    }

    public record Cancelamento(Long id, String responsavel, StatusReserva status) {}
}
