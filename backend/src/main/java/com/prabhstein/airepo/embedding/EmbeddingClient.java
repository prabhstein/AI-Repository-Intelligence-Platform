package com.prabhstein.airepo.embedding;

public interface EmbeddingClient {
    double[] embed(String input);

    String complete(String prompt);
}
