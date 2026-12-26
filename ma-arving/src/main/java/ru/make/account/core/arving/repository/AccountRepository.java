package ru.make.account.core.arving.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ru.make.account.core.arving.model.Account;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findById(Long id);

    List<Account> findAllByActualTrueAndAccountCreatorOrderByCreatedDesc(UUID accountCreator);

    List<Account> findAllByAccountCreatorOrderByCreatedDesc(UUID accountCreator);

    // Атомарное изменение баланса без чтения-записи: исключает lost update при параллельных операциях.
    @Modifying(flushAutomatically = true)
    @Query("update Account a set a.currentSum = a.currentSum + :delta " +
            "where a.id = :id and a.accountCreator = :accountCreator")
    int addSum(Long id, BigDecimal delta, UUID accountCreator);
}
