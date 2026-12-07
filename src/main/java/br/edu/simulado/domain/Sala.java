package br.edu.simulado.domain;

import jakarta.persistence.*;

@Entity
public class Sala {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String localizacao;
    private int capacidade;
    private boolean ativa;

    protected Sala() {}

    public Sala(String nome, String localizacao, int capacidade, boolean ativa) {
        this.nome = nome;
        this.localizacao = localizacao;
        this.capacidade = capacidade;
        this.ativa = ativa;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getLocalizacao() {
        return localizacao;
    }

    public int getCapacidade() {
        return capacidade;
    }

    public boolean getAtiva() {
        return ativa;
    }
}
