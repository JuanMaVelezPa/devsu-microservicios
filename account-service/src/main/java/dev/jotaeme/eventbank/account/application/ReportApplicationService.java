package dev.jotaeme.eventbank.account.application;

import dev.jotaeme.eventbank.account.application.dto.AccountReportView;
import dev.jotaeme.eventbank.account.application.dto.ReportQuery;
import dev.jotaeme.eventbank.account.application.dto.ReportView;
import dev.jotaeme.eventbank.account.application.dto.TransactionReportView;
import dev.jotaeme.eventbank.account.application.port.AccountRepositoryPort;
import dev.jotaeme.eventbank.account.application.port.CustomerReferenceRepositoryPort;
import dev.jotaeme.eventbank.account.application.port.TransactionRepositoryPort;
import dev.jotaeme.eventbank.account.domain.exception.CustomerNotFoundException;
import dev.jotaeme.eventbank.account.domain.model.Account;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import dev.jotaeme.eventbank.account.domain.model.Transaction;
import dev.jotaeme.eventbank.account.infrastructure.observability.BusinessMetrics;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReportApplicationService {

    private final CustomerReferenceRepositoryPort customerReferenceRepository;
    private final AccountRepositoryPort accountRepository;
    private final TransactionRepositoryPort transactionRepository;
    private final BusinessMetrics businessMetrics;

    public ReportApplicationService(
            CustomerReferenceRepositoryPort customerReferenceRepository,
            AccountRepositoryPort accountRepository,
            TransactionRepositoryPort transactionRepository,
            BusinessMetrics businessMetrics) {
        this.customerReferenceRepository = customerReferenceRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.businessMetrics = businessMetrics;
    }

    public ReportView generate(ReportQuery query) {
        validateQuery(query);

        CustomerReference customer = customerReferenceRepository.findByName(query.customerName().trim())
                .orElseThrow(CustomerNotFoundException::new);

        List<AccountReportView> accounts = accountRepository.findByCustomerIdOrderByIdAsc(customer.getId()).stream()
                .map(account -> toAccountReportView(account, query))
                .toList();

        businessMetrics.incrementReportGenerated();
        return new ReportView(
                customer.getName(),
                query.from(),
                query.to(),
                accounts
        );
    }

    private void validateQuery(ReportQuery query) {
        if (query.from() == null) {
            throw new IllegalArgumentException("from: is required");
        }
        if (query.to() == null) {
            throw new IllegalArgumentException("to: is required");
        }
        if (query.customerName() == null || query.customerName().isBlank()) {
            throw new IllegalArgumentException("customerName: is required");
        }
        if (query.from().isAfter(query.to())) {
            throw new IllegalArgumentException("from: must not be after to");
        }
    }

    private AccountReportView toAccountReportView(Account account, ReportQuery query) {
        LocalDateTime from = query.from().atStartOfDay();
        LocalDateTime to = query.to().atTime(LocalTime.MAX);

        List<TransactionReportView> transactions = transactionRepository
                .findByAccountIdAndDateBetweenOrderByDateAscIdAsc(account.getId(), from, to)
                .stream()
                .map(this::toTransactionReportView)
                .toList();

        return new AccountReportView(account.getAccountNumber(), account.getBalance(), transactions);
    }

    private TransactionReportView toTransactionReportView(Transaction transaction) {
        return new TransactionReportView(
                transaction.getDate(),
                transaction.getAmount(),
                transaction.getBalanceAfter()
        );
    }
}
