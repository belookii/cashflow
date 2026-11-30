package com.promoit.cashflow.core.impl;

import com.promoit.cashflow.core.NotificationService;
import com.promoit.cashflow.core.ReportService;
import com.promoit.cashflow.core.Session;
import com.promoit.cashflow.model.BudgetStatus;
import com.promoit.cashflow.model.CategoryType;
import com.promoit.cashflow.model.Money;
import com.promoit.cashflow.model.ReportFilter;
import com.promoit.cashflow.model.Summary;
import com.promoit.cashflow.model.TransactionType;
import com.promoit.cashflow.model.Wallet;
import java.util.List;

/** Подсчёт статистики по кошельку текущего пользователя. */
public final class ReportServiceImpl implements ReportService {

    private final Session session;
    private final NotificationService notifications;

    public ReportServiceImpl(Session session, NotificationService notifications) {
        this.session = session;
        this.notifications = notifications;
    }

    @Override
    public Summary summary(ReportFilter filter) {
        Wallet wallet = session.requireWallet();
        ReportFilter safeFilter = filter == null ? ReportFilter.all() : filter;
        for (String category : safeFilter.categories()) {
            boolean known = safeFilter.types().stream().anyMatch(type -> wallet.hasCategory(
                    type == TransactionType.INCOME ? CategoryType.INCOME : CategoryType.EXPENSE, category));
            if (!known) {
                notifications.warn("Категория не найдена: " + category + " — она исключена из подсчёта");
            }
        }
        Summary summary = wallet.summary(safeFilter);
        if (summary.income().signum() == 0 && summary.expense().signum() == 0) {
            notifications.info("Нет операций, подходящих под выбранные условия");
        }
        boolean fullPicture = safeFilter.types().contains(TransactionType.INCOME)
                && safeFilter.types().contains(TransactionType.EXPENSE)
                && safeFilter.categories().isEmpty();
        if (fullPicture && summary.expense().compareTo(summary.income()) > 0) {
            notifications.warn("Расходы превысили доходы на "
                    + Money.format(summary.expense().subtract(summary.income())));
        }
        return summary;
    }

    @Override
    public List<BudgetStatus> budgetStatuses() {
        Wallet wallet = session.requireWallet();
        List<BudgetStatus> statuses = wallet.budgetStatuses();
        if (statuses.isEmpty()) {
            notifications.info("Бюджеты не установлены");
        }
        return statuses;
    }
}
