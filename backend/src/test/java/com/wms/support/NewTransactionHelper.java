package com.wms.support;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Supplier;

/**
 * Runs work in a brand-new, independent transaction (REQUIRES_NEW) that
 * commits on its own - used where a test needs a fully-committed fixture
 * before a separate thread's transaction can see it.
 */
@Component
public class NewTransactionHelper {

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public <T> T call(Supplier<T> work) {
        return work.get();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void run(Runnable work) {
        work.run();
    }
}
