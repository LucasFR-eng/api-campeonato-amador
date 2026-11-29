package br.edu.satc.varzea.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import jakarta.persistence.GeneratedValue;

@Entity
@Table(name = "campeonato")

public class Campeonato {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  private String nome;
  @Enumerated(EnumType.STRING)
  private Modalidade modalidade;
  private Integer temporada;
  private LocalDate dataInicio;
  private LocalDate dataFim;
  private Integer maxTimes;
  @Enumerated(EnumType.STRING)
  private StatusCampeonato status;

  public Campeonato(){

  }

  public Campeonato(String nome, Modalidade modalidade, Integer temporada, LocalDate dataInicio, LocalDate dataFim, Integer maxTimes, StatusCampeonato status){
    this.nome = nome;
    this.modalidade = modalidade;
    this.temporada = temporada;
    this.dataInicio = dataInicio;
    this.dataFim = dataFim;
    this.maxTimes = maxTimes;
    this.status = status;
  }

  public Long getId() {
    return id;
  }

  public String getNome() {
    return nome;
  }

  public void setNome(String nome) {
    this.nome = nome;
  }

  public Modalidade getModalidade() {
    return modalidade;
  }

  public void setModalidade(Modalidade modalidade) {
    this.modalidade = modalidade;
  }

  public Integer getTemporada() {
    return temporada;
  }

  public void setTemporada(Integer temporada) {
    this.temporada = temporada;
  }

  public LocalDate getDataInicio() {
    return dataInicio;
  }

  public void setDataInicio(LocalDate dataInicio) {
    this.dataInicio = dataInicio;
  }

  public LocalDate getDataFim() {
    return dataFim;
  }

  public void setDataFim(LocalDate dataFim) {
    this.dataFim = dataFim;
  }

  public Integer getMaxTimes() {
    return maxTimes;
  }

  public void setMaxTimes(Integer maxTimes) {
    this.maxTimes = maxTimes;
  }

  public StatusCampeonato getStatus() {
    return status;
  }

  public void setStatus(StatusCampeonato status) {
    this.status = status;
  }
};

