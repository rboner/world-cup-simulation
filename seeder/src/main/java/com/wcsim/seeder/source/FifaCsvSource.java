package com.wcsim.seeder.source;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.wcsim.seeder.model.FifaPlayerRow;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class FifaCsvSource {

    private final CsvMapper csv = buildMapper();

    public List<FifaPlayerRow> read(Path file) throws IOException {
        CsvSchema schema = CsvSchema.emptySchema().withHeader();
        List<FifaPlayerRow> out = new ArrayList<>();
        try (MappingIterator<FifaPlayerRow> it = csv.readerFor(FifaPlayerRow.class)
                .with(schema).readValues(file.toFile())) {
            while (it.hasNext()) out.add(it.next());
        }
        return out;
    }

    /**
     * EA FC CSV cells sometimes store numeric columns as "86.0" (OVR for GK)
     * or leave them blank ("").  Default Jackson Integer deserialization
     * rejects both.  This module truncates decimals and treats blanks as null.
     */
    private static CsvMapper buildMapper() {
        CsvMapper m = new CsvMapper();
        SimpleModule module = new SimpleModule();
        module.addDeserializer(Integer.class, new FlexibleIntegerDeserializer());
        m.registerModule(module);
        return m;
    }

    private static final class FlexibleIntegerDeserializer extends JsonDeserializer<Integer> {
        @Override
        public Integer deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            String text = p.getText();
            if (text == null) return null;
            text = text.trim();
            if (text.isEmpty()) return null;
            try {
                return (int) Math.round(Double.parseDouble(text));
            } catch (NumberFormatException e) {
                return null;  // e.g. "4★" in skill/weak-foot cols
            }
        }
    }
}
