package com.agencia.financeiro.projeto;

import com.agencia.financeiro.empresa.dao.EmpresaRepository;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.projeto.dao.ColunaKanbanRepository;
import com.agencia.financeiro.projeto.model.ColunaKanban;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EnabledIfEnvironmentVariable(named = "TEST_DATABASE_URL", matches = ".+")
class ColunaKanbanRepositoryTest {

    @Autowired
    private ColunaKanbanRepository repository;
    @Autowired
    private EmpresaRepository empresas;

    @DynamicPropertySource
    static void configurarBanco(DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", () -> System.getenv("TEST_DATABASE_URL"));
        registro.add("spring.datasource.username", () -> System.getenv("TEST_DATABASE_USERNAME"));
        registro.add("spring.datasource.password", () -> System.getenv("TEST_DATABASE_PASSWORD"));
    }

    @Test
    void devePersistirColunaKanban() {
        Empresa empresa = new Empresa();
        empresa.setNome("Empresa de teste Kanban");
        Long empresaId = empresas.saveAndFlush(empresa).getId();

        ColunaKanban coluna = new ColunaKanban();
        coluna.setNome("Teste");
        coluna.setOrdem(1);
        coluna.setEssencial(false);
        coluna.setEmpresaId(empresaId);
        Long colunaId = repository.saveAndFlush(coluna).getId();

        assertThat(colunaId).isNotNull();
        assertThat(repository.findByEmpresaIdOrderByOrdem(empresaId)).singleElement()
                .satisfies(salva -> {
                    assertThat(salva.getId()).isEqualTo(colunaId);
                    assertThat(salva.getNome()).isEqualTo("Teste");
                });
    }
}
