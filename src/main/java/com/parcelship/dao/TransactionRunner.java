package com.parcelship.dao;

import java.util.function.Supplier;

/** Runs several database changes as one unit: all of them are saved, or none. */
public interface TransactionRunner {

    <T> T inTransaction(Supplier<T> work);
}
