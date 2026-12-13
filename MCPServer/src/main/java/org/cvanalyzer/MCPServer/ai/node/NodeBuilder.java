package org.cvanalyzer.MCPServer.ai.node;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.agent.*;
import org.springframework.core.ParameterizedTypeReference;

public class NodeBuilder implements Agent<String, String> {
    @Override
    public @Nullable String getName() {
        return "";
    }

    @Override
    public @Nullable String getDescription() {
        return "";
    }

    @Override
    public ParameterizedTypeReference<String> getInputType() {
        return null;
    }

    @Override
    public ParameterizedTypeReference<String> getOutputType() {
        return null;
    }

    @Override
    public AgentRunResult<String> result(String input, RunIdentification runId) {
        return null;
    }

    @Override
    public AgentRun<String> run(String input, RunIdentification runId, boolean modelStreaming) {
        return null;
    }

    @Override
    public AgentRunResult<String> nestedResult(String input, ExecutionContext parentContext, String name, ExecutionContextPropagation propagation) {
        return null;
    }

    @Override
    public <R> AgentRunResult<String> resumeNestedResult(ExecutionContext parentContext, String name, ExecutionContextPropagation propagation, @Nullable R value) {
        return null;
    }

    @Override
    public <R> AgentRunResult<String> resumeResult(RunIdentification runId, R value) {
        return null;
    }

    @Override
    public <R> AgentRun<String> resumeRun(RunIdentification runId, R value, boolean modelStreaming) {
        return null;
    }
}
