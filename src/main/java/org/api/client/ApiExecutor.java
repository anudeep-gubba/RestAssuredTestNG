package org.api.client;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.api.model.TestCase;

public class ApiExecutor {

    public static Response execute(TestCase testCase,
                                   String baseUrl,
                                   String requestBody) {

        RequestSpecification request =
                RestAssured.given().baseUri(baseUrl);

        if (testCase.getHeaders() != null) {
            request.headers(testCase.getHeaders());
        }

        if ("BODY".equalsIgnoreCase(testCase.getParameterType())) {
            request.body(requestBody);
        }

        return request
                .when()
                .request(
                        testCase.getRequestType(),
                        testCase.getEndPoint()
                );
    }
}
