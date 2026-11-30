package com.promoit.cashflow.core;

import com.promoit.cashflow.model.BudgetStatus;
import com.promoit.cashflow.model.ReportFilter;
import com.promoit.cashflow.model.Summary;
import java.util.List;

/** Подсчёт сводок по операциям и состояние бюджетов. */
public interface ReportService {

    Summary summary(ReportFilter filter);

    List<BudgetStatus> budgetStatuses();
}
