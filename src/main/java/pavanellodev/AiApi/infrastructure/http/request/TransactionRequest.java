package pavanellodev.AiApi.infrastructure.http.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import pavanellodev.AiApi.application.input.PersistTransactionInput;
import pavanellodev.AiApi.domain.Category;

public record TransactionRequest(
        @NotBlank(message = "must not be blank") String description,
        @NotNull(message = "must not be null") Category category,
        @Positive(message = "must be greater than zero") long amount) {
    public PersistTransactionInput toInput() {
        return new PersistTransactionInput(description, amount, category);
    }
}
