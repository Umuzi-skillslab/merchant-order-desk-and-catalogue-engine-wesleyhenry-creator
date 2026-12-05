package risk;

import domain.Transaction;

public interface RiskEvaluator {

    RiskLevel evaluate(Transaction transaction);
}
