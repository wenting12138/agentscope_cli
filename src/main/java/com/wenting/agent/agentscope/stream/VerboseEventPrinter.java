package com.wenting.agent.agentscope.stream;

public final class VerboseEventPrinter {

    private final StreamLogPrinter streamLogPrinter = new StreamLogPrinter();

    public void startBlock(ToolExecutionContext context, String label, String header) {
        context.reset();
        context.setActiveVerboseLabel(label);
        streamLogPrinter.startBlock(label, header);
        if (header != null && !header.isBlank()) {
            context.lastVerboseBlock().append(header);
        }
    }

    public void appendDelta(ToolExecutionContext context, String label, String delta) {
        if (delta == null || delta.isEmpty()) {
            return;
        }
        if (context.activeVerboseLabel() == null || !context.activeVerboseLabel().equals(label)) {
            startBlock(context, label, null);
        }
        String current = context.lastVerboseBlock().toString();
        if (delta.startsWith(current) && !current.isEmpty()) {
            String suffix = delta.substring(current.length());
            if (!suffix.isEmpty()) {
                if ("tool".equals(label)) {
                    streamLogPrinter.appendInline(suffix);
                }
                context.lastVerboseBlock().append(suffix);
            }
            return;
        }
        if ("tool".equals(label)) {
            streamLogPrinter.appendInline(delta);
        }
        context.lastVerboseBlock().append(delta);
    }

    public void endBlock(ToolExecutionContext context, String label) {
        endBlock(context, label, null);
    }

    public void endBlock(ToolExecutionContext context, String label, String suffix) {
        if ("tool".equals(label)) {
            streamLogPrinter.finishInlineBlock();
            context.reset();
            return;
        }
        streamLogPrinter.endBlock(label, suffix);
        context.reset();
    }

    public void printFailure(String label, String message) {
        streamLogPrinter.print(new StreamLogEvent(label, "fail", message), true);
    }
}
