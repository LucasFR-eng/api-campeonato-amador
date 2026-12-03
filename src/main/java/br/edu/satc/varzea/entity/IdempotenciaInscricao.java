package br.edu.satc.varzea.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Entidade de apoio da carta-desafio: registra a primeira resposta dada a uma Idempotency-Key,
 * para que o reenvio da mesma inscrição não crie um segundo registro.
 */
@Entity
@Table(name = "idempotencia_inscricao")
public class IdempotenciaInscricao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String chave;
    private Long timeId;
    private Long campeonatoId;
    private String payloadHash;

    @Column(columnDefinition = "text")
    private String resposta;

    private Long inscricaoId;
    private LocalDateTime criadoEm;
    private LocalDateTime expiraEm;

    public IdempotenciaInscricao() {
    }

    public IdempotenciaInscricao(String chave, Long timeId, Long campeonatoId, String payloadHash, String resposta,
                                 Long inscricaoId, LocalDateTime criadoEm, LocalDateTime expiraEm) {
        this.chave = chave;
        this.timeId = timeId;
        this.campeonatoId = campeonatoId;
        this.payloadHash = payloadHash;
        this.resposta = resposta;
        this.inscricaoId = inscricaoId;
        this.criadoEm = criadoEm;
        this.expiraEm = expiraEm;
    }

    public Long getId() {
        return id;
    }

    public String getChave() {
        return chave;
    }

    public Long getTimeId() {
        return timeId;
    }

    public Long getCampeonatoId() {
        return campeonatoId;
    }

    public String getPayloadHash() {
        return payloadHash;
    }

    public String getResposta() {
        return resposta;
    }

    public Long getInscricaoId() {
        return inscricaoId;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getExpiraEm() {
        return expiraEm;
    }
}
