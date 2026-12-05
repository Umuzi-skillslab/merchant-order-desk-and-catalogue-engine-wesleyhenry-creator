package routing;

import domain.Transaction;

public interface RoutingEngine {

    RouteDecision route(Transaction transaction);

}
