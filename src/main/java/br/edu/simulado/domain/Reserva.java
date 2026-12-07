package br.edu.simulado.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Reserva {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String responsavel;
    private String emailResponsavel;
    private int quantidadeParticipantes;
    private LocalDateTime dataHoraInicio;
    private LocalDateTime dataHoraFim;
    private String finalidade;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sala_id")
    private Sala sala;

    @Enumerated(EnumType.STRING)
    private StatusReserva status = StatusReserva.AGENDADA;

    public void atualizar(String responsavel, String emailResponsavel, int quantidadeParticipantes,
                          LocalDateTime dataHoraInicio, LocalDateTime dataHoraFim, String finalidade, Sala sala) {
        this.responsavel = responsavel;
        this.emailResponsavel = emailResponsavel;
        this.quantidadeParticipantes = quantidadeParticipantes;
        this.dataHoraInicio = dataHoraInicio;
        this.dataHoraFim = dataHoraFim;
        this.finalidade = finalidade;
        this.sala = sala;
    }

    public void cancelar() {
        status = StatusReserva.CANCELADA;
    }

    public Long getId() {
        return id;
    }

    public String getResponsavel() {
        return responsavel;
    }

    public String getEmailResponsavel() {
        return emailResponsavel;
    }

    public int getQuantidadeParticipantes() {
        return quantidadeParticipantes;
    }

    public LocalDateTime getDataHoraInicio() {
        return dataHoraInicio;
    }

    public LocalDateTime getDataHoraFim() {
        return dataHoraFim;
    }

    public String getFinalidade() {
        return finalidade;
    }

    public Sala getSala() {
        return sala;
    }

    public StatusReserva getStatus() {
        return status;
    }
}
