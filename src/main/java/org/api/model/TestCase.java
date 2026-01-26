package org.api.model;

import java.util.List;
import java.util.Map;

public class TestCase {

    private String testCaseId;
    private String testCaseName;
    private String description;
    private List<String> tags;
    private Map<String, String> headers;
    private String parameterType;
    private String requestType;
    private String endPoint;
    private String requestTemplate;
    private int expectedStatus;

    public String getTestCaseId() { return testCaseId; }
    public String getTestCaseName() { return testCaseName; }
    public String getDescription() { return description; }
    public List<String> getTags() { return tags; }
    public Map<String, String> getHeaders() { return headers; }
    public String getParameterType() { return parameterType; }
    public String getRequestType() { return requestType; }
    public String getEndPoint() { return endPoint; }
    public String getRequestTemplate() { return requestTemplate; }
    public int getExpectedStatus() { return expectedStatus; }
}
