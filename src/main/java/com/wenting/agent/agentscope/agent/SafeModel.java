package com.wenting.agent.agentscope.agent;

import io.agentscope.core.message.Msg;
import io.agentscope.core.model.ChatResponse;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.model.Model;
import io.agentscope.core.model.ToolSchema;
import reactor.core.publisher.Flux;

import java.util.List;

public final class SafeModel implements Model {

    private final Model delegate;
    private final GenerateOptions defaultOptions;

    public SafeModel(Model delegate, GenerateOptions defaultOptions) {
        this.delegate = delegate;
        this.defaultOptions = defaultOptions;
    }

    @Override
    public Flux<ChatResponse> stream(List<Msg> msgs, List<ToolSchema> tools, GenerateOptions options) {
        return delegate.stream(msgs, tools, options != null ? options : defaultOptions);
    }

    @Override
    public String getModelName() {
        return delegate.getModelName();
    }

    @Override
    public boolean supportsNativeStructuredOutput() {
        return delegate.supportsNativeStructuredOutput();
    }
}
