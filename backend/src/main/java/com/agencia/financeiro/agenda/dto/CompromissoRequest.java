package com.agencia.financeiro.agenda.dto;

import com.agencia.financeiro.agenda.enums.TipoCompromisso;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class CompromissoRequest {
    @NotBlank @Size(max = 120)
    private String titulo;
    @NotNull
    private LocalDate data;
    @JsonFormat(pattern = "HH:mm")
    private LocalTime horaInicio;
    @JsonFormat(pattern = "HH:mm")
    private LocalTime horaFim;
    @NotNull
    private Boolean diaInteiro;
    @Positive
    private Long clienteId;
    @Positive
    private Long projetoId;
    @NotNull
    private TipoCompromisso tipo;
    @Size(max = 2000)
    private String observacoes;
}
