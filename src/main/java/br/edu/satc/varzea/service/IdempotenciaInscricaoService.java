package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.InscricaoRequest;
import br.edu.satc.varzea.dto.InscricaoResponse;
import br.edu.satc.varzea.entity.IdempotenciaInscricao;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.exception.RequisicaoInvalidaException;
import br.edu.satc.varzea.repository.IdempotenciaInscricaoRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Carta-desafio (issue #1): torna o POST de inscrição idempotente pelo cabeçalho {@code Idempotency-Key}.
 * <ul>
 *     <li>mesma chave + mesmo payload: devolve a resposta da primeira chamada, sem criar outra inscrição;</li>
 *     <li>mesma chave + payload diferente: 409, sem alterar o registro original;</li>
 *     <li>a chave é isolada por time e expira após o TTL ({@code varzea.idempotencia.ttl}).</li>
 * </ul>
 * Sem o cabeçalho, o controller nem passa por aqui.
 */
@Service
public class IdempotenciaInscricaoService {

    static final int TAMANHO_MAXIMO_CHAVE = 100;

    private final IdempotenciaInscricaoRepository repository;
    private final InscricaoService inscricaoService;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final Duration ttl;

    public IdempotenciaInscricaoService(IdempotenciaInscricaoRepository repository, InscricaoService inscricaoService,
                                        ObjectMapper objectMapper, Clock clock,
                                        @Value("${varzea.idempotencia.ttl:PT24H}") Duration ttl) {
        this.repository = repository;
        this.inscricaoService = inscricaoService;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.ttl = ttl;
    }

    /** Resultado do POST: a resposta e se ela é a repetição de uma chamada anterior. */
    public record Resultado(InscricaoResponse resposta, boolean repetida) {
    }

    /**
     * Tudo numa transação só: se a inscrição falhar (422, 409...), a chave não é gravada e o cliente
     * pode reenviar depois de corrigir o problema.
     */
    @Transactional
    public Resultado inscrever(String chave, Long campeonatoId, InscricaoRequest request) {
        validarChave(chave);
        LocalDateTime agora = LocalDateTime.now(clock);
        repository.removerExpiradas(agora);

        String hash = hashDoPayload(campeonatoId, request);
        Optional<IdempotenciaInscricao> existente = repository.findByChaveAndTimeId(chave, request.timeId());
        if (existente.isPresent()) {
            IdempotenciaInscricao registro = existente.get();
            if (!registro.getPayloadHash().equals(hash)) {
                throw new ConflitoException("A Idempotency-Key '" + chave + "' já foi usada para este time com outro "
                        + "conteúdo (campeonato " + registro.getCampeonatoId() + "). Use uma chave nova.");
            }
            return new Resultado(lerResposta(registro.getResposta()), true);
        }

        InscricaoResponse resposta = inscricaoService.inscrever(campeonatoId, request);
        repository.save(new IdempotenciaInscricao(chave, request.timeId(), campeonatoId, hash,
                escreverResposta(resposta), resposta.id(), agora, agora.plus(ttl)));
        return new Resultado(resposta, false);
    }

    private void validarChave(String chave) {
        if (chave == null || chave.isBlank() || chave.length() > TAMANHO_MAXIMO_CHAVE) {
            throw new RequisicaoInvalidaException("O cabeçalho Idempotency-Key deve ter entre 1 e "
                    + TAMANHO_MAXIMO_CHAVE + " caracteres.");
        }
    }

    /** O "payload" é o campeonato da rota mais o corpo; os dois definem qual inscrição está sendo pedida. */
    static String hashDoPayload(Long campeonatoId, InscricaoRequest request) {
        String canonico = "campeonatoId=" + campeonatoId + "|timeId=" + request.timeId();
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(canonico.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível na JVM", e);
        }
    }

    private String escreverResposta(InscricaoResponse resposta) {
        try {
            return objectMapper.writeValueAsString(resposta);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar a resposta da inscrição", e);
        }
    }

    private InscricaoResponse lerResposta(String json) {
        try {
            return objectMapper.readValue(json, InscricaoResponse.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao ler a resposta guardada da Idempotency-Key", e);
        }
    }
}
