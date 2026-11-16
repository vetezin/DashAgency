package com.agencia.financeiro.painel.service;

import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import com.agencia.financeiro.despesa.dao.DespesaRepository;
import com.agencia.financeiro.painel.dto.PainelResponse;
import com.agencia.financeiro.painel.model.TotalDiario;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class PainelService {
    private final ReceitaRepository receitas;
    private final DespesaRepository despesas;
    private final UsuarioAutenticadoService usuarioAtual;
    private final Clock relogio;

    @Autowired
    public PainelService(ReceitaRepository receitas, DespesaRepository despesas,
                         UsuarioAutenticadoService usuarioAtual) {
        this(receitas, despesas, usuarioAtual, Clock.system(ZoneId.of("America/Sao_Paulo")));
    }

    PainelService(ReceitaRepository receitas, DespesaRepository despesas,
                  UsuarioAutenticadoService usuarioAtual, Clock relogio) {
        this.receitas = receitas;
        this.despesas = despesas;
        this.usuarioAtual = usuarioAtual;
        this.relogio = relogio;
    }

    public PainelResponse obterResumo() {
        Long empresaId = usuarioAtual.exigirUsuarioAtual().empresaId();
        LocalDate hoje = LocalDate.now(relogio);
        LocalDate inicio = hoje.withDayOfMonth(1);
        Map<LocalDate, BigDecimal> entradas = porData(receitas.agruparPorVencimento(empresaId, inicio, hoje.plusDays(1)));
        Map<LocalDate, BigDecimal> saidas = porData(despesas.agruparPorVencimento(empresaId, inicio, hoje.plusDays(1)));
        BigDecimal receita = new BigDecimal("0.00");
        BigDecimal despesa = new BigDecimal("0.00");
        List<PainelResponse.PontoDiario> serie = new ArrayList<>();
        for (LocalDate dia = inicio; !dia.isAfter(hoje); dia = dia.plusDays(1)) {
            receita = receita.add(entradas.getOrDefault(dia, BigDecimal.ZERO));
            despesa = despesa.add(saidas.getOrDefault(dia, BigDecimal.ZERO));
            serie.add(new PainelResponse.PontoDiario(dia, receita, despesa));
        }
        BigDecimal resultado = receita.subtract(despesa);
        BigDecimal margem = receita.signum() == 0 ? null
                : resultado.multiply(new BigDecimal("100")).divide(receita, 2, RoundingMode.HALF_EVEN);
        return new PainelResponse(inicio.toString().substring(0, 7), receita, despesa, resultado, margem,
                List.of(), List.of(), List.of(), null, inicio, hoje, serie);
    }

    private Map<LocalDate, BigDecimal> porData(List<TotalDiario> totais) {
        return totais.stream().collect(Collectors.toMap(TotalDiario::getData, TotalDiario::getTotal));
    }
}
