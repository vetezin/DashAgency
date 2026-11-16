package com.agencia.financeiro.compartilhado.validacao;

import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import java.util.Locale;
import org.springframework.http.HttpStatus;

public final class ValidacaoCadastro {
    private ValidacaoCadastro() {}

    public static String normalizarTextoObrigatorio(String valor) {
        return valor == null ? null : valor.strip();
    }

    public static String normalizarTextoOpcional(String valor) {
        String normalizado = normalizarTextoObrigatorio(valor);
        return normalizado == null || normalizado.isEmpty() ? null : normalizado;
    }

    public static String extrairDigitos(String valor) {
        return valor == null ? null : valor.replaceAll("[^0-9]", "");
    }

    public static String normalizarEmail(String valor) {
        return valor == null ? null : valor.strip().toLowerCase(Locale.ROOT);
    }

    public static String normalizarDocumento(String valor) {
        String normalizado = extrairDigitos(valor);
        if (normalizado != null && !isCpfValido(normalizado) && !isCnpjValido(normalizado)) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "CPF ou CNPJ invalido.");
        }
        return normalizado;
    }

    public static String normalizarCnpj(String valor) {
        String normalizado = extrairDigitos(valor);
        if (normalizado != null && !isCnpjValido(normalizado)) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "CNPJ invalido.");
        }
        return normalizado;
    }

    public static String normalizarTelefone(String valor) {
        String normalizado = extrairDigitos(valor);
        if (normalizado != null && normalizado.length() != 10 && normalizado.length() != 11) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Telefone deve conter DDD e 8 ou 9 digitos.");
        }
        return normalizado;
    }

    public static boolean isCpfValido(String valor) {
        if (!possuiDigitosDocumento(valor, 11)) {
            return false;
        }
        int primeiro = calcularDigitoCpf(valor.substring(0, 9));
        int segundo = calcularDigitoCpf(valor.substring(0, 9) + primeiro);
        return valor.endsWith("" + primeiro + segundo);
    }

    public static boolean isCnpjValido(String valor) {
        if (!possuiDigitosDocumento(valor, 14)) {
            return false;
        }
        int primeiro = calcularDigitoCnpj(valor.substring(0, 12));
        int segundo = calcularDigitoCnpj(valor.substring(0, 12) + primeiro);
        return valor.endsWith("" + primeiro + segundo);
    }

    private static boolean possuiDigitosDocumento(String valor, int tamanho) {
        return valor != null && valor.matches("[0-9]{" + tamanho + "}")
                && !valor.equals(String.valueOf(valor.charAt(0)).repeat(tamanho));
    }

    private static int calcularDigitoCpf(String valor) {
        int total = 0;
        for (int i = 0; i < valor.length(); i++) {
            total += (valor.charAt(i) - '0') * (valor.length() + 1 - i);
        }
        int resto = total * 10 % 11;
        return resto == 10 ? 0 : resto;
    }

    private static int calcularDigitoCnpj(String valor) {
        int total = 0;
        int peso = 2;
        for (int i = valor.length() - 1; i >= 0; i--) {
            total += (valor.charAt(i) - '0') * peso;
            peso = peso == 9 ? 2 : peso + 1;
        }
        int resto = total % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
