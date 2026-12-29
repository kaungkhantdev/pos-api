package com.astronity.pos.store.service;

import com.astronity.pos.store.dto.StoreRequest;
import com.astronity.pos.store.dto.StoreResponse;

public interface StoreService {
    StoreResponse createStore(StoreRequest request);
    StoreResponse updateStore(Long id, StoreRequest request);
    StoreResponse getStoreById(Long id);
}
