package ru.make.account.core.arving.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import ru.make.account.core.arving.model.Ticket;
import ru.make.account.core.arving.model.TicketDirectionEnum;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {
    Optional<Ticket> findById(Long id);

    List<Ticket> findByAccountIdAndDateBetweenOrderByDateAsc(Long accountId, LocalDate dateBegin, LocalDate dateEnd);

    List<Ticket> findByAccountIdAndDateBetweenAndTicketDirectionOrderByDateAsc(
            Long accountId, LocalDate dateBegin, LocalDate dateEnd, TicketDirectionEnum ticketDirection);
}
