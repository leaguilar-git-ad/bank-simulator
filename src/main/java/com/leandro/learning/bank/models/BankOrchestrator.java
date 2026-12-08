package com.leandro.learning.bank.models;

import com.leandro.learning.bank.entities.*;
import com.leandro.learning.bank.exception.BankException;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.math.BigDecimal;

@ApplicationScoped
public class BankOrchestrator {
	private static final Logger LOG = Logger.getLogger(BankOrchestrator.class);
	private final Map<String, Transaction> transactions = new ConcurrentHashMap<>();
	@ConfigProperty(name = "bank.simulator.timeout-delay-ms")
	long timeoutDelayMs;

	public BankPaymentResponse create(CreateBankRequest request) {
		Transaction transaction = transactions.computeIfAbsent(request.reference(), key -> new Transaction(request));
		synchronized (transaction) {
			if (transaction.amount.compareTo(request.amount()) != 0
					|| !transaction.currency.equals(request.currency())) {
				throw new BankException(409, "Reference already exists with different payment data");
			}
			return transaction.response();
		}
	}

	public BankPaymentResponse find(String reference) {
		Transaction transaction = require(reference);
		synchronized (transaction) {
			return transaction.response();
		}
	}

	public BankTransactionView inspect(String reference) {
		Transaction transaction = require(reference);
		synchronized (transaction) {
			return transaction.view();
		}
	}

	public BankTransactionView configure(String reference, SimulationRequest request) {
		Transaction transaction = require(reference);
		synchronized (transaction) {
			transaction.scenario = request.scenario();
			transaction.delayMs = request.delayMs();
			return transaction.view();
		}
	}

	public DebitOutcome debit(String reference) {
		
		Transaction transaction = require(reference);
		Scenario scenario;
		long delay;
		BankPaymentResponse response;
		
		synchronized (transaction) {
			// Un mismo identificador no puede causar un segundo débito.
			if (transaction.status != BankStatus.CREATED) {
				return new DebitOutcome(transaction.response(), false);
			}
			
			scenario = transaction.scenario;
			delay = transaction.delayMs;
			switch (scenario) {
			case APPROVED, ERROR_AFTER_DEBIT, TIMEOUT_AFTER_DEBIT -> transaction.approve();
			case REFUSED -> transaction.status = BankStatus.REFUSED;
			case PENDING, GENERIC_ERROR -> transaction.status = BankStatus.PENDING;
			case ERROR_BEFORE_DEBIT -> {
				/* Sin efecto financiero. */ }
			}
			response = transaction.response();
			LOG.infof("Debit reference=%s scenario=%s status=%s debitCount=%d", reference, scenario, transaction.status,
					transaction.debitCount);
		}
		// El efecto bancario se registra antes de simular la respuesta o su demora.
		// No mantener el monitor durante la espera.
		pause(scenario == Scenario.TIMEOUT_AFTER_DEBIT ? Math.max(delay, timeoutDelayMs) : delay);
		return switch (scenario) {
		case ERROR_BEFORE_DEBIT, ERROR_AFTER_DEBIT ->
			throw new BankException(500, "No se pudo realizar la transaccion, intente mas tarde.");
		default -> new DebitOutcome(response, scenario == Scenario.GENERIC_ERROR);
		};
	}

	public record DebitOutcome(BankPaymentResponse response, boolean genericError) {
	}

	public BankTransactionView resolve(String reference, BankStatus status) {
		Transaction transaction = require(reference);
		synchronized (transaction) {
			if (status != BankStatus.APPROVED && status != BankStatus.REFUSED) {
				throw new BankException(400, "Use APPROVED or REFUSED");
			}
			
			if (transaction.status == status) {
				return transaction.view();
			}
			
			if (transaction.status != BankStatus.PENDING) {
				throw new BankException(409, "Only pending transactions can be resolved");
			}
			
			if (status == BankStatus.APPROVED) {
				transaction.approve();
			} else {
				transaction.status = BankStatus.REFUSED;
			}
			
			return transaction.view();
		}
	}

	private Transaction require(String reference) {
		Transaction transaction = transactions.get(reference);
		if (transaction == null)
			throw new BankException(404, "Bank transaction not found");
		return transaction;
	}

	private void pause(long delay) {
		try {
			Thread.sleep(delay);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new BankException(503, "Simulation interrupted; query original transaction");
		}
	}

	private static final class Transaction {
		final String reference;
		final String bankReference = "BANK-" + UUID.randomUUID();
		final BigDecimal amount;
		final String currency;
		BankStatus status = BankStatus.CREATED;
		int debitCount;
		Scenario scenario = Scenario.APPROVED;
		long delayMs;

		Transaction(CreateBankRequest r) {
			reference = r.reference();
			amount = r.amount();
			currency = r.currency();
		}

		void approve() {
			if (debitCount == 0)
				debitCount++;
			status = BankStatus.APPROVED;
		}

		BankPaymentResponse response() {
			String code = switch (status) {
			case CREATED -> "N";
			case PENDING -> "C";
			case APPROVED -> "A";
			case REFUSED -> "R";
			};
			return new BankPaymentResponse(reference, bankReference, code, amount, currency, status.name());
		}

		BankTransactionView view() {
			return new BankTransactionView(reference, bankReference, amount, currency, status, debitCount > 0,
					debitCount, scenario, delayMs);
		}
	}
}
