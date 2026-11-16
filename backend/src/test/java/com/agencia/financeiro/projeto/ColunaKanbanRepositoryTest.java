package com.agencia.financeiro.projeto;

import com.agencia.financeiro.projeto.dao.ColunaKanbanRepository;
import com.agencia.financeiro.projeto.model.ColunaKanban;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class ColunaKanbanRepositoryTest {

    @Autowired
    private ColunaKanbanRepository repository;

    @Test
    void devePersistirColunaKanban() {
        ColunaKanban coluna = new ColunaKanban();
        coluna.setNome("Teste");
        coluna.setOrdem(1);
        coluna.setEssencial(false);
        coluna.setEmpresaId(1L);

        ColunaKanban salva = repository.save(coluna);

        assertThat(salva.getId()).isNotNull();
        assertThat(salva.getNome()).isEqualTo("Teste");
    }
}
