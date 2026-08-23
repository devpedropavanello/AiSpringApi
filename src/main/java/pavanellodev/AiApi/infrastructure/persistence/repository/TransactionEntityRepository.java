package pavanellodev.AiApi.infrastructure.persistence.repository;

import pavanellodev.AiApi.domain.Category;
import pavanellodev.AiApi.infrastructure.persistence.entity.TransactionEntity;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.UUID;

public interface TransactionEntityRepository extends CrudRepository<TransactionEntity, UUID> {
    List<TransactionEntity> findAllByCategory(Category category);
}
