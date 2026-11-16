package com.agencia.financeiro.autenticacao.seguranca;

public record UsuarioAutenticado(Long usuarioId, Long empresaId, String perfil) {}
