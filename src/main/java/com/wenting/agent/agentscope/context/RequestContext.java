package com.wenting.agent.agentscope.context;

import com.wenting.agent.agentscope.request.RequestClassifier;
import com.wenting.agent.agentscope.request.RequestPromptFactory;
import com.wenting.agent.agentscope.request.RequestType;

public record RequestContext(
        InputMode inputMode,
        QuerySource querySource,
        RequestType requestType,
        String rawInput,
        String agentInput,
        boolean workspaceChangeRequest
) {

    public static RequestContext from(String input, InputMode inputMode, QuerySource querySource) {
        RequestType requestType = RequestClassifier.classify(input);
        return new RequestContext(
                inputMode,
                querySource,
                requestType,
                input,
                RequestPromptFactory.build(requestType, input),
                requestType == RequestType.WORKSPACE_CHANGE
        );
    }
}
