package com.agencia.financeiro.agenda;

import com.agencia.financeiro.agenda.controller.AgendaController;
import com.agencia.financeiro.agenda.dao.CompromissoRepository;
import com.agencia.financeiro.agenda.enums.TipoCompromisso;
import com.agencia.financeiro.agenda.model.Compromisso;
import com.agencia.financeiro.agenda.service.AgendaService;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.compartilhado.exception.TratadorExcecoesApi;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.projeto.service.ProjetoService;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AgendaHttpTest {
    static final String ROTA = "/api/agenda/compromissos";
    static final String JSON = """
        {"titulo":"Reuniao", "data":"2026-11-14", "hora_inicio":"09:00", "hora_fim":"10:30",
         "dia_inteiro":false, "cliente_id":null, "projeto_id":null, "tipo":"reuniao", "observacoes":null}
        """;
    CompromissoRepository repository;
    MockMvc mvc;
    @BeforeEach void preparar() {
        repository = mock(CompromissoRepository.class);
        var empresas = mock(EmpresaService.class); var empresa = new Empresa(); empresa.setId(1L);
        when(empresas.obterReferencia(1L)).thenReturn(empresa);
        when(repository.saveAndFlush(any())).thenAnswer(i -> {
            Compromisso c = i.getArgument(0); c.setId(7L); return c;
        });
        var service = new AgendaService(repository, mock(ClienteService.class), mock(ProjetoService.class),
                empresas, new UsuarioAutenticadoService(), java.time.Clock.fixed(
                        java.time.Instant.parse("2026-11-15T01:30:00Z"), java.time.ZoneOffset.UTC));
        var mapper = JsonMapper.builder().findAndAddModules().build();
        mvc = MockMvcBuilders.standaloneSetup(new AgendaController(service))
                .setControllerAdvice(new TratadorExcecoesApi())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper)).build();
        autenticar("owner");
    }
    void autenticar(String perfil) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UsuarioAutenticado(2L, 1L, perfil), "", List.of()));
    }
    @AfterEach void limpar() { SecurityContextHolder.clearContext(); }
    @Test void postPassadoRetorna422SemPersistir() throws Exception {
        mvc.perform(post(ROTA).contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.replace("2026-11-14", "2026-11-13")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detalhe").value("Nao e permitido criar compromisso em data anterior a hoje."));
        verify(repository, never()).saveAndFlush(any());
    }
    @Test void postFuturoPermitido() throws Exception {
        mvc.perform(post(ROTA).contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.replace("2026-11-14", "2026-11-15")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data[0]").value(2026))
                .andExpect(jsonPath("$.data[1]").value(11))
                .andExpect(jsonPath("$.data[2]").value(15));
    }
    @Test void post201SnakeCaseEnumMinusculoEHorariosSemSegundos() throws Exception {
        mvc.perform(post(ROTA).contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.tipo").value("reuniao"))
                .andExpect(jsonPath("$.hora_inicio").value("09:00"))
                .andExpect(jsonPath("$.hora_fim").value("10:30"))
                .andExpect(jsonPath("$.dia_inteiro").value(false))
                .andExpect(jsonPath("$.empresa_id").doesNotExist())
                .andExpect(jsonPath("$.horaInicio").doesNotExist());
    }
    @Test void listaArrayEConsultaInclusivaPorEmpresa() throws Exception {
        var data = LocalDate.of(2026, 11, 14); var c = compromisso();
        when(repository.listar(1L, data, data)).thenReturn(List.of(c));
        mvc.perform(get(ROTA).param("data_inicio", "2026-11-14").param("data_fim", "2026-11-14"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(7));
        verify(repository).listar(1L, data, data);
        mvc.perform(get(ROTA).param("data_inicio", "2026-11-15").param("data_fim", "2026-11-14"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(get(ROTA)).andExpect(status().isBadRequest());
    }
    @Test void getPutEDelete204() throws Exception {
        when(repository.buscarPorIdEEmpresaId(7L, 1L)).thenReturn(Optional.of(compromisso()));
        mvc.perform(get(ROTA + "/7")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(7));
        mvc.perform(put(ROTA + "/7").contentType(MediaType.APPLICATION_JSON).content(JSON.replace("Reuniao", "Editado").replace("2026-11-14", "2000-01-01")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.titulo").value("Editado"))
                .andExpect(jsonPath("$.data[0]").value(2000))
                .andExpect(jsonPath("$.data[1]").value(1))
                .andExpect(jsonPath("$.data[2]").value(1));
        mvc.perform(delete(ROTA + "/7")).andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(repository).delete(any());
    }
    @Test void rejeitaEntradaInvalidaSemPersistir() throws Exception {
        for (String json : List.of(JSON.replace("\"reuniao\"", "\"REUNIAO\""),
                JSON.replace("09:00", "09:00:01"), JSON.replace("10:30", "08:00"),
                JSON.replace("Reuniao", " "), JSON.replace("Reuniao", "a".repeat(121)),
                JSON.replace("\"observacoes\":null", "\"observacoes\":\"" + "a".repeat(2001) + "\""),
                JSON.replace("\"cliente_id\":null", "\"cliente_id\":-1"),
                JSON.replace("\"dia_inteiro\":false", "\"dia_inteiro\":null"))) {
            mvc.perform(post(ROTA).contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isUnprocessableEntity());
        }
        verify(repository, never()).saveAndFlush(any());
    }
    @Test void diaInteiroSemHorariosEPermissoes() throws Exception {
        String inteiro = JSON.replace("\"09:00\"", "null").replace("\"10:30\"", "null")
                .replace("\"dia_inteiro\":false", "\"dia_inteiro\":true");
        mvc.perform(post(ROTA).contentType(MediaType.APPLICATION_JSON).content(inteiro))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.dia_inteiro").value(true));
        autenticar("member");
        mvc.perform(post(ROTA).contentType(MediaType.APPLICATION_JSON).content(JSON)).andExpect(status().isForbidden());
        mvc.perform(put(ROTA + "/7").contentType(MediaType.APPLICATION_JSON).content(JSON)).andExpect(status().isForbidden());
        mvc.perform(delete(ROTA + "/7")).andExpect(status().isForbidden());
        SecurityContextHolder.clearContext();
        mvc.perform(get(ROTA + "/7")).andExpect(status().isUnauthorized());
    }
    @Test void conversorPersisteExatamenteEnumTextual() {
        var conversor = new TipoCompromisso.Conversor();
        for (var tipo : TipoCompromisso.values()) {
            assertEquals(tipo.getValorExterno(), conversor.convertToDatabaseColumn(tipo));
            assertEquals(tipo, conversor.convertToEntityAttribute(tipo.getValorExterno()));
        }
        assertThrows(IllegalArgumentException.class, () -> conversor.convertToEntityAttribute("REUNIAO"));
    }
    Compromisso compromisso() {
        var c = new Compromisso(); c.setId(7L); c.setTitulo("Reuniao"); c.setData(LocalDate.of(2026, 11, 14));
        c.setTipo(TipoCompromisso.REUNIAO); c.setHoraInicio(LocalTime.of(9, 0)); c.setHoraFim(LocalTime.of(10, 30));
        return c;
    }
}
