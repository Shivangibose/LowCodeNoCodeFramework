package com.lowcodenowcode.api.context;

import org.testng.Assert;
import org.testng.annotations.Test;

public class ScenarioContextTest {
    @Test
    public void storesAndReadsScenarioVariables() {
        ScenarioContext context = new ScenarioContext();

        context.saveVariable("createdUserId", "42");

        Assert.assertEquals(context.getVariable("createdUserId"), "42");
    }

    @Test
    public void failsWhenScenarioVariableIsMissing() {
        ScenarioContext context = new ScenarioContext();

        IllegalArgumentException error = Assert.expectThrows(
                IllegalArgumentException.class,
                () -> context.getVariable("missingId")
        );
        Assert.assertTrue(error.getMessage().contains("missingId"));
    }

    @Test
    public void clearsVariablesOnReset() {
        ScenarioContext context = new ScenarioContext();
        context.saveVariable("createdUserId", "42");

        context.reset();

        Assert.expectThrows(IllegalArgumentException.class, () -> context.getVariable("createdUserId"));
    }
}
