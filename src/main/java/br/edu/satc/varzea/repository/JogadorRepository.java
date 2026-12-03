package br.edu.satc.varzea.repository;

import br.edu.satc.varzea.entity.Jogador;
import br.edu.satc.varzea.entity.Posicao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface JogadorRepository extends JpaRepository<Jogador, Long>, JpaSpecificationExecutor<Jogador> {

    boolean existsByCpf(String cpf);

    boolean existsByCpfAndIdNot(String cpf, Long id);

    boolean existsByTimeIdAndNumeroCamisa(Long timeId, Integer numeroCamisa);

    boolean existsByTimeIdAndNumeroCamisaAndIdNot(Long timeId, Integer numeroCamisa, Long id);

    boolean existsByTimeId(Long timeId);

    /** Carrega o time junto na listagem, para não fazer uma consulta por jogador. */
    @Override
    @EntityGraph(attributePaths = "time")
    Page<Jogador> findAll(Specification<Jogador> spec, Pageable pageable);

    static Specification<Jogador> doTime(Long timeId) {
        return (root, query, cb) -> timeId == null ? null : cb.equal(root.get("time").get("id"), timeId);
    }

    static Specification<Jogador> naPosicao(Posicao posicao) {
        return (root, query, cb) -> posicao == null ? null : cb.equal(root.get("posicao"), posicao);
    }

    static Specification<Jogador> nomeContem(String nome) {
        return (root, query, cb) -> nome == null || nome.isBlank() ? null
                : cb.like(cb.lower(root.get("nome")), "%" + nome.toLowerCase() + "%");
    }
}
