package org.api.utils;

import org.api.model.TestSuite;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.LoaderOptions;

import java.io.InputStream;

public class YamlLoader {

    public static TestSuite loadTestSuite(String filePath) {

        LoaderOptions options = new LoaderOptions();
        Constructor constructor = new Constructor(TestSuite.class, options);
        Yaml yaml = new Yaml(constructor);

        InputStream is = YamlLoader.class
                .getClassLoader()
                .getResourceAsStream(filePath);

        if (is == null) {
            throw new RuntimeException("YAML file not found: " + filePath);
        }

        return yaml.load(is);
    }
}
