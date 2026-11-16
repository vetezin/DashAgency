package com.agencia.financeiro.agenda.service;

import com.agencia.financeiro.agenda.dao.CompromissoRepository;
import com.agencia.financeiro.agenda.dto.CompromissoRequest;
import com.agencia.financeiro.agenda.dto.CompromissoResponse;
import com.agencia.financeiro.agenda.model.Compromisso;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.projeto.model.Projeto;
import com.agencia.financeiro.projeto.service.ProjetoService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AgendaService {
    private final CompromissoRepository compromissos;
    private final ClienteService clientes;
    private final ProjetoService projetos;
    private final EmpresaService empresas;
    private final UsuarioAutenticadoService usuarioAtual;
    private final Clock relogio;

    @org.springframework.beans.factory.annotation.Autowired
    public AgendaService(CompromissoRepository compromissos, ClienteService clientes, ProjetoService projetos,
            EmpresaService empresas, UsuarioAutenticadoService usuarioAtual) {
        this(compromissos, clientes, projetos, empresas, usuarioAtual, Clock.systemUTC());
    }

    public AgendaService(CompromissoRepository compromissos, ClienteService clientes, ProjetoService projetos,
            EmpresaService empresas, UsuarioAutenticadoService usuarioAtual, Clock relogio) {
        this.compromissos = compromissos;
        this.clientes = clientes;
        this.projetos = projetos;
        this.empresas = empresas;
        this.usuarioAtual = usuarioAtual;
        this.relogio = relogio;
    }

    public List<CompromissoResponse> listar(LocalDate inicio, LocalDate fim) {
        Long empresaId = usuarioAtual.exigirUsuarioAtual().empresaId();
        if (inicio == null || fim == null || fim.isBefore(inicio)) {
            throw invalido("Informe intervalo de datas valido.");
        }
        return compromissos.listar(empresaId, inicio, fim).stream().map(CompromissoResponse::deEntidade).toList();
    }

    public CompromissoResponse buscar(Long id) {
        return CompromissoResponse.deEntidade(buscarEntidade(id, usuarioAtual.exigirUsuarioAtual().empresaId()));
    }

    @Transactional
    public CompromissoResponse criar(CompromissoRequest requisicao) {
        Long empresaId = usuarioAtual.exigirEditor().empresaId();
        Compromisso compromisso = new Compromisso();
        compromisso.setEmpresa(empresas.obterReferencia(empresaId));
        String fuso = compromisso.getEmpresa().getFusoHorario();
        ZoneId zona = fuso == null || fuso.isBlank() ? ZoneOffset.UTC : ZoneId.of(fuso);
        if (requisicao.getData() != null && requisicao.getData().isBefore(LocalDate.now(relogio.withZone(zona)))) {
            throw invalido("Nao e permitido criar compromisso em data anterior a hoje.");
        }
        aplicarDados(compromisso, requisicao, empresaId);
        return salvar(compromisso);
    }

    @Transactional
    public CompromissoResponse atualizar(Long id, CompromissoRequest requisicao) {
        Long empresaId = usuarioAtual.exigirEditor().empresaId();
        Compromisso compromisso = buscarEntidade(id, empresaId);
        aplicarDados(compromisso, requisicao, empresaId);
        return salvar(compromisso);
    }

    @Transactional
    public void excluir(Long id) {
        Compromisso compromisso = buscarEntidade(id, usuarioAtual.exigirEditor().empresaId());
        compromissos.delete(compromisso);
        compromissos.flush();
    }

    private Compromisso buscarEntidade(Long id, Long empresaId) {
        return compromissos.buscarPorIdEEmpresaId(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Compromisso nao encontrado."));
    }

    private void aplicarDados(Compromisso c, CompromissoRequest r, Long empresaId) {
        if (r.getTitulo() == null || r.getTitulo().isBlank() || r.getTitulo().length() > 120
                || r.getData() == null || r.getTipo() == null || r.getDiaInteiro() == null
                || (r.getObservacoes() != null && r.getObservacoes().length() > 2000)) {
            throw invalido("Dados do compromisso invalidos.");
        }
        if (!r.getDiaInteiro() && (r.getHoraInicio() == null || r.getHoraFim() == null
                || !r.getHoraFim().isAfter(r.getHoraInicio())
                || r.getHoraInicio().getSecond() != 0 || r.getHoraInicio().getNano() != 0
                || r.getHoraFim().getSecond() != 0 || r.getHoraFim().getNano() != 0)) {
            throw invalido("Informe horario inicial e final, com fim posterior ao inicio no mesmo dia.");
        }
        if (r.getProjetoId() != null && r.getClienteId() == null) {
            throw invalido("Projeto exige cliente vinculado.");
        }
        Cliente cliente = r.getClienteId() == null ? null : clientes.validarVinculo(r.getClienteId(), empresaId);
        Projeto projeto = r.getProjetoId() == null ? null : projetos.validarVinculoFinanceiro(r.getProjetoId(), empresaId);
        if (projeto != null && (projeto.getCliente() == null
                || !Objects.equals(projeto.getCliente().getId(), r.getClienteId()))) {
            throw invalido("Projeto nao pertence ao cliente informado.");
        }
        c.setTitulo(r.getTitulo().strip());
        c.setData(r.getData());
        c.setDiaInteiro(r.getDiaInteiro());
        c.setHoraInicio(r.getDiaInteiro() ? null : r.getHoraInicio());
        c.setHoraFim(r.getDiaInteiro() ? null : r.getHoraFim());
        c.setCliente(cliente);
        c.setProjeto(projeto);
        c.setTipo(r.getTipo());
        c.setObservacoes(r.getObservacoes());
    }

    private CompromissoResponse salvar(Compromisso compromisso) {
        try {
            return CompromissoResponse.deEntidade(compromissos.saveAndFlush(compromisso));
        } catch (DataIntegrityViolationException falha) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Vinculos do compromisso foram alterados. Recarregue os dados.");
        }
    }

    private ExcecaoApi invalido(String mensagem) {
        return new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, mensagem);
    }
}
