package com.lowcodenowcode.api.runner;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;

@CucumberOptions(
        features = "src/test/resources/features",
        glue = "com.lowcodenowcode.api.steps",
        plugin = {
                "pretty",
                "json:target/cucumber-reports/cucumber.json",
                "html:target/cucumber-reports/basic-html"
        },
        monochrome = true
)
// TestNG discovers this class through src/test/resources/suites/testng.xml.
public class TestRunner extends AbstractTestNGCucumberTests {
}
