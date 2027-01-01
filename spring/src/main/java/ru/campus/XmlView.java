package ru.campus;

import java.io.IOException;
import com.fasterxml.jackson.core.JsonGenerator;
import org.springframework.http.converter.xml.MappingJackson2XmlHttpMessageConverter;
import org.springframework.stereotype.Component;

@Component
public class XmlView extends MappingJackson2XmlHttpMessageConverter {
    @Override
    protected void writePrefix(JsonGenerator generator, Object object) throws IOException {
        generator.writeRaw("<?xml-stylesheet type=\"text/xsl\" href=\"/catalog.xsl\"?>\n");
    }
}
