package com.lostslot.infrastructure.persistence;

import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.port.JackpotPoolRepository;
import org.springframework.stereotype.Repository;

import java.util.concurrent.atomic.AtomicReference;

@Repository
public class InMemoryJackpotPoolRepository implements JackpotPoolRepository {

    private final AtomicReference<JackpotPool> poolRef = new AtomicReference<>(new JackpotPool());

    @Override
    public JackpotPool load() {
        return poolRef.get();
    }

    @Override
    public void save(JackpotPool pool) {
        poolRef.set(pool);
    }
}
