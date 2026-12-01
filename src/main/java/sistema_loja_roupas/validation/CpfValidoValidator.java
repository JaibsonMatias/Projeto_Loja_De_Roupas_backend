package sistema_loja_roupas.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CpfValidoValidator implements ConstraintValidator<CpfValido, String> {
    @Override
    public boolean isValid(String cpf, ConstraintValidatorContext context) {
        if (cpf == null || !cpf.matches("\\d{11}")) {
            return false;
        }
        if (cpf.chars().distinct().count() == 1) {
            return false;
        }

        int soma = 0;
        for (int indice = 0; indice < 9; indice++) {
            soma += (cpf.charAt(indice) - '0') * (10 - indice);
        }
        int primeiroDigito = (soma * 10) % 11;
        if (primeiroDigito == 10) {
            primeiroDigito = 0;
        }
        if (primeiroDigito != cpf.charAt(9) - '0') {
            return false;
        }

        soma = 0;
        for (int indice = 0; indice < 10; indice++) {
            soma += (cpf.charAt(indice) - '0') * (11 - indice);
        }
        int segundoDigito = (soma * 10) % 11;
        if (segundoDigito == 10) {
            segundoDigito = 0;
        }
        return segundoDigito == cpf.charAt(10) - '0';
    }
}
