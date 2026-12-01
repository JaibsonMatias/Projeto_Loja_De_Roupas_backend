package sistema_loja_roupas.validation;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;
import java.util.Locale;

public class EmailTrimDeserializer extends JsonDeserializer<String> {
    @Override
    public String deserialize(JsonParser parser, DeserializationContext context)
            throws IOException {
        String valor = parser.getValueAsString();
        return valor == null ? null : valor.trim().toLowerCase(Locale.ROOT);
    }
}
