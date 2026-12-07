package br.edu.simulado.dto;

import br.edu.simulado.domain.Sala;
import jakarta.validation.constraints.*;

public final class Salas {
    private Salas() {}

    public record Entrada(@NotBlank String nome, @NotBlank String localizacao,
                          @NotNull @Positive Integer capacidade, @NotNull Boolean ativa) {}

    public record Resposta(Long id, String nome, String localizacao, int capacidade, boolean ativa) {
        public static Resposta de(Sala sala) {
            return new Resposta(sala.getId(), sala.getNome(), sala.getLocalizacao(), sala.getCapacidade(), sala.getAtiva());
        }
    }
}
