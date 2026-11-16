package com.agencia.financeiro.agenda.dto;

import com.agencia.financeiro.agenda.enums.TipoCompromisso;
import com.agencia.financeiro.agenda.model.Compromisso;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record CompromissoResponse(Long id, String titulo, LocalDate data,
        @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
        @JsonFormat(pattern = "HH:mm") LocalTime horaFim, boolean diaInteiro,
        Long clienteId, String clienteNome, Long projetoId, String projetoNome,
        TipoCompromisso tipo, String observacoes, OffsetDateTime criadoEm, OffsetDateTime atualizadoEm) {
    public static CompromissoResponse deEntidade(Compromisso c) {
        return new CompromissoResponse(c.getId(), c.getTitulo(), c.getData(), c.getHoraInicio(), c.getHoraFim(),
                c.isDiaInteiro(), c.getCliente() == null ? null : c.getCliente().getId(),
                c.getCliente() == null ? null : c.getCliente().getNome(),
                c.getProjeto() == null ? null : c.getProjeto().getId(),
                c.getProjeto() == null ? null : c.getProjeto().getNome(),
                c.getTipo(), c.getObservacoes(), c.getCriadoEm(), c.getAtualizadoEm());
    }
}
