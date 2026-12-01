package sistema_loja_roupas.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CpfValidoValidatorTest {
    private final CpfValidoValidator validator = new CpfValidoValidator();

    @Test
    void aceitaCpfValido() {
        assertTrue(validator.isValid("52998224725", null));
    }

    @Test
    void rejeitaCpfComDigitoInvalido() {
        assertFalse(validator.isValid("52998224726", null));
    }

    @Test
    void rejeitaCpfRepetido() {
        assertFalse(validator.isValid("11111111111", null));
    }
}
