package com.SmartAG.utils;  // 或者你喜欢的包

import java.util.function.Consumer;

public class ToolProgressContext {
    private static final ThreadLocal<Consumer<String>> PROGRESS_CONSUMER = new ThreadLocal<>();

    public static void setConsumer(Consumer<String> consumer) {
        PROGRESS_CONSUMER.set(consumer);
    }

    public static void emit(String message) {
        Consumer<String> consumer = PROGRESS_CONSUMER.get();
        if (consumer != null) {
            consumer.accept(message);
        }
    }

    public static void clear() {
        PROGRESS_CONSUMER.remove();
    }
}