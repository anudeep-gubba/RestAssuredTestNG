package org.api.utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Objects;

public class JsonTemplateUtils {

    public static String prepareRequest(String templatePath,
                                        Map<String, Object> testData)
            throws Exception {

        String json = new String(
                Files.readAllBytes(
                        Paths.get(
                                Objects.requireNonNull(
                                        JsonTemplateUtils.class
                                                .getClassLoader()
                                                .getResource(templatePath)
                                ).toURI()
                        )
                )
        );

        for (Map.Entry<String, Object> entry : testData.entrySet()) {
            json = json.replace(
                    "{{" + entry.getKey() + "}}",
                    entry.getValue().toString()
            );
        }
        return json;
    }
}
