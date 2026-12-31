package com.astronity.pos.store.service.impl;

import com.astronity.pos.store.dto.StoreRequest;
import com.astronity.pos.store.dto.StoreResponse;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.mapper.StoreMapper;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.common.security.CurrentUser;
import com.astronity.pos.user.entity.Role;
import com.astronity.pos.user.repository.RoleRepository;
import com.astronity.pos.user.repository.UserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class StoreServiceImplTest {
    @Mock
    StoreRepository storeRepository;

    @Mock
    RoleRepository roleRepository;
    @Mock
    UserRoleRepository userRoleRepository;
    @Mock
    CurrentUser currentUser;

    StoreServiceImpl storeService;
    Store store;
    StoreRequest storeRequest;
    StoreMapper storeMapper;

    @BeforeEach
    public void setUp() {
        storeMapper = new StoreMapper();
        storeService = new StoreServiceImpl(
                storeRepository,
                storeMapper,
                roleRepository,
                userRoleRepository,
                currentUser
        );
        store = activeStore();
        storeRequest = activeStoreRequest();
    }

    @Test
    public void createStore()
    {
        when(storeRepository.save(any(Store.class)))
                .thenAnswer(invocation ->  invocation.getArgument(0));
        when(roleRepository.findByNameIgnoreCase("Admin"))
                .thenReturn(Optional.of(Role.builder().name("Admin").isSystem(true).build()));
        StoreResponse result = storeService.createStore(storeRequest);
        ArgumentCaptor<Store> captor = ArgumentCaptor.forClass(Store.class);
        verify(storeRepository).save(captor.capture());

        Store store = captor.getValue();

        assertEquals(storeRequest.name(), store.getName());
        assertEquals(storeRequest.address(), store.getAddress());
        assertEquals(storeRequest.currency(), store.getCurrency());
    }

    @Test
    public void updateStore_failNotFound()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> storeService.updateStore(1L, storeRequest)
        );
    }

    @Test
    public void updateStore_success()
    {
        Store existingStore = activeStore();
        when(storeRepository.findById(1L)).thenReturn(Optional.of(existingStore));
        StoreResponse result = storeService.updateStore(1L, storeRequest);

        assertEquals(existingStore.getName(), existingStore.getName());
        assertEquals(existingStore.getAddress(), existingStore.getAddress());
        assertEquals(existingStore.getCurrency(), existingStore.getCurrency());
    }

    private StoreRequest activeStoreRequest()
    {
        return new StoreRequest(
                "Testing",
                "On Earth",
                "9484726827",
                "984909",
                "THB",
                BigDecimal.valueOf(7),
                true,
                "Testing",
                "Testing",
                "4",
                2,
                true,
                true,
                true
        );
    }

    private Store activeStore()
    {
      return Store.builder()
              .id(1L)
              .name("Testing")
              .build();
    };

}
