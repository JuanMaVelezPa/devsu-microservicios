package dev.jotaeme.eventbank.account.api.mapper;

import dev.jotaeme.eventbank.account.api.dto.AccountReportResponse;
import dev.jotaeme.eventbank.account.api.dto.ReportResponse;
import dev.jotaeme.eventbank.account.api.dto.TransactionReportResponse;
import dev.jotaeme.eventbank.account.application.dto.AccountReportView;
import dev.jotaeme.eventbank.account.application.dto.ReportView;
import dev.jotaeme.eventbank.account.application.dto.TransactionReportView;

public final class ReportApiMapper {

    private ReportApiMapper() {
    }

    public static ReportResponse toResponse(ReportView view) {
        return new ReportResponse(
                view.customerId(),
                view.customerName(),
                view.from(),
                view.to(),
                view.accounts().stream().map(ReportApiMapper::toAccountResponse).toList()
        );
    }

    private static AccountReportResponse toAccountResponse(AccountReportView view) {
        return new AccountReportResponse(
                view.accountNumber(),
                view.currentBalance(),
                view.transactions().stream().map(ReportApiMapper::toTransactionResponse).toList()
        );
    }

    private static TransactionReportResponse toTransactionResponse(TransactionReportView view) {
        return new TransactionReportResponse(view.date(), view.amount(), view.balanceAfter());
    }
}
