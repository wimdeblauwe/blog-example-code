package com.wimdeblauwe.examples.spendleaf.infrastructure.stereotype;

import org.springframework.stereotype.Component;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A use case that is not one transaction, because it calls something outside the database, like the storage of
 * receipts. A call like that can take seconds, and should not keep a connection of the pool for that long.
 * The use case starts its own short transactions around it, with {@code TransactionOperations}.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component
public @interface UseCaseWithoutTransaction {
}
