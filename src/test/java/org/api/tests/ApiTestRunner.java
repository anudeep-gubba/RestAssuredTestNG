package org.api.tests;

import io.restassured.response.Response;
import org.api.client.ApiExecutor;
import org.api.model.TestCase;
import org.api.model.TestSuite;
import org.api.utils.JsonTemplateUtils;
import org.api.utils.TestDataUtils;
import org.api.utils.YamlLoader;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Map;

public class ApiTestRunner {

    @Test
    public void runYamlDrivenTests() throws Exception {

        TestSuite suite =
                YamlLoader.loadTestSuite("testscripts/TestScripts.yaml");

        for (TestCase testCase : suite.getTestCases()) {

            Map<String, Object> testData =
                    TestDataUtils.getTestData(testCase.getTestCaseId());

            String requestBody =
                    JsonTemplateUtils.prepareRequest(
                            "requestTemplates/" + testCase.getRequestTemplate(),
                            testData
                    );

            Response response =
                    ApiExecutor.execute(
                            testCase,
                            suite.getBaseUrl(),
                            requestBody
                    );

            Assert.assertEquals(
                    response.getStatusCode(),
                    testCase.getExpectedStatus(),
                    testCase.getTestCaseName() + " FAILED"
            );
        }
    }
}
