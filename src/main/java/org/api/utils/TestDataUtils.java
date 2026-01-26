package org.api.utils;

import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.Map;

public class TestDataUtils {

    public static Map<String, Object> getTestData(String testCaseId) {
        Yaml yaml = new Yaml();
        InputStream is = TestDataUtils.class
                .getClassLoader()
                .getResourceAsStream("testdata/TestData.yaml");

        Map<String, Object> data = yaml.load(is);
        return (Map<String, Object>) data.get(testCaseId);
    }
}
