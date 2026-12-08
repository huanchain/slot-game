package com.lostslot.domain.port;

import com.lostslot.domain.model.aggregate.JackpotPool;

public interface JackpotPoolRepository {

    JackpotPool load();

    void save(JackpotPool pool);
}
