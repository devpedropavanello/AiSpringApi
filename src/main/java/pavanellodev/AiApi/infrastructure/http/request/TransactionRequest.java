package pavanellodev.AiApi.infrastructure.http.request;

import pavanellodev.AiApi.application.input.PersistTransactionInput;
import pavanellodev.AiApi.domain.Category;

public record TransactionRequest(String description, Category category, long amount) {
    public PersistTransactionInput toInput() {
        return new PersistTransactionInput(description, amount, category);
    }
}
