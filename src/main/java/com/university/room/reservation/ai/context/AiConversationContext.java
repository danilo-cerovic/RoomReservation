package com.university.room.reservation.ai.context;

import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AiConversationContext {

    private final ThreadLocal<Context> currentContext = new ThreadLocal<>();

    public void set(String conversationId, Long userId) {
        currentContext.set(new Context(conversationId, userId, null));
    }

    public Optional<String> getConversationId() {
        return Optional.ofNullable(currentContext.get())
                .map(Context::conversationId);
    }

    public Optional<Long> getUserId() {
        return Optional.ofNullable(currentContext.get())
                .map(Context::userId);
    }

    public void clear() {
        currentContext.remove();
    }

    public void setPreparedDraftId(String draftId) {
        Context context = currentContext.get();
        currentContext.set(new Context(context.conversationId(), context.userId(), draftId));
    }

    public Optional<String> getPreparedDraftId() {
        return Optional.ofNullable(currentContext.get()).map(Context::preparedDraftId);
    }

    private record Context(String conversationId, Long userId, String preparedDraftId) {
    }
}
