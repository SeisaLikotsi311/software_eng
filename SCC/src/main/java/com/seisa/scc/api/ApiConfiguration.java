package com.seisa.scc.api;

import com.seisa.scc.bonus.BonusFactory;
import com.seisa.scc.calculation.CommissionCalculator;
import com.seisa.scc.calculation.PayoutService;
import com.seisa.scc.config.ConnectionFactory;
import com.seisa.scc.config.JdbcConnectionFactory;
import com.seisa.scc.notify.PayrollNotifier;
import com.seisa.scc.notify.SalesManagerNotifier;
import com.seisa.scc.notify.StatementPublisher;
import com.seisa.scc.persistence.JdbcDealRepository;
import com.seisa.scc.persistence.JdbcSalespersonRepository;
import com.seisa.scc.persistence.JdbcStatementRepository;
import com.seisa.scc.plan.CommissionPlanFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Creates the objects the API needs and connects them.
 *
 * <p>This does for the API what {@code SccApplication} does by hand for the
 * terminal app. Spring calls each {@code @Bean} method once, keeps the result, and
 * passes it to whatever asks for that type. That is Dependency Inversion with a
 * framework doing the connecting.
 */
@Configuration
class ApiConfiguration {
    /** Connects to Supabase. Tests replace this with a temporary local database. */
    @Bean
    ConnectionFactory connectionFactory() {
        return new JdbcConnectionFactory();
    }

    /** Looks up one salesperson for a calculation, and lists all of them for the dropdown. */
    @Bean
    JdbcSalespersonRepository salespersonRepository(ConnectionFactory connections) {
        return new JdbcSalespersonRepository(connections);
    }

    /** Saves each new statement, and reads the saved ones for the history. */
    @Bean
    JdbcStatementRepository statementRepository(ConnectionFactory connections) {
        return new JdbcStatementRepository(connections);
    }

    /** Turns plan codes in requests into plans. */
    @Bean
    CommissionPlanFactory commissionPlanFactory() {
        return new CommissionPlanFactory();
    }

    /** Turns bonus codes in requests into bonuses. */
    @Bean
    BonusFactory bonusFactory() {
        return new BonusFactory();
    }

    /**
     * Subscribes payroll and the sales manager, whose messages appear in the
     * server's output. The statement printer is left out because the API returns
     * the statement to the caller.
     */
    @Bean
    StatementPublisher statementPublisher() {
        StatementPublisher publisher = new StatementPublisher();
        publisher.subscribe(new PayrollNotifier(System.out));
        publisher.subscribe(new SalesManagerNotifier(System.out));
        return publisher;
    }

    /** Builds the same service the terminal menu uses. */
    @Bean
    PayoutService payoutService(
            ConnectionFactory connections,
            JdbcSalespersonRepository salespeople,
            JdbcStatementRepository statements,
            CommissionPlanFactory plans,
            StatementPublisher publisher) {
        return new PayoutService(
                salespeople,
                new JdbcDealRepository(connections),
                statements,
                plans,
                new CommissionCalculator(),
                publisher);
    }
}
