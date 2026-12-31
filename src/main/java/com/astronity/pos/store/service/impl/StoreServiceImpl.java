package com.astronity.pos.store.service.impl;

import com.astronity.pos.store.dto.StoreRequest;
import com.astronity.pos.store.dto.StoreResponse;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.mapper.StoreMapper;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.store.service.StoreService;
import jakarta.transaction.Transactional;
import com.astronity.pos.common.security.CurrentUser;
import com.astronity.pos.user.entity.Role;
import com.astronity.pos.user.entity.UserRole;
import com.astronity.pos.user.repository.RoleRepository;
import com.astronity.pos.user.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StoreServiceImpl implements StoreService {
    private final StoreRepository storeRepository;
    private final StoreMapper storeMapper;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final CurrentUser currentUser;

    /** whoever opens a store becomes its first Admin; without a role there, nobody could use it */
    @Override
    @Transactional
    public StoreResponse createStore(StoreRequest request) {
        Store store = Store.builder()
                .name(request.name())
                .address(request.address())
                .currency(request.currency())
                .phone(request.phone())
                .taxId(request.taxId())
                .currency(request.currency())
                .taxRate(request.taxRate())
                .pricesIncludeTax(request.pricesIncludeTax())
                .receiptHeader(request.receiptHeader())
                .receiptFooter(request.receiptFooter())
                .paperSize(request.paperSize())
                .receiptCopies(request.receiptCopies())
                .autoPrintReceipt(request.autoPrintReceipt())
                .autoPrintTicket(request.autoPrintTicket())
                .openDrawerOnCash(request.openDrawerOnCash())
                .build();
        Store saved = storeRepository.save(store);

        UserRole firstAdmin = new UserRole();
        firstAdmin.setUser(currentUser.reference());
        firstAdmin.setRole(roleRepository.findByNameIgnoreCase(Role.ADMIN).orElseThrow());
        firstAdmin.setStore(saved);
        firstAdmin.setGrantedId(currentUser.reference());
        userRoleRepository.save(firstAdmin);
        return storeMapper.toStoreResponse(saved);
    }

    @Override
    @Transactional
    public StoreResponse updateStore(Long id, StoreRequest request)
    {
        Store store = storeRepository.findById(id)
                .orElseThrow(() -> new StoreNotFoundException(id));
        store.setName(request.name());
        store.setAddress(request.address());
        store.setCurrency(request.currency());
        store.setPhone(request.phone());
        store.setTaxId(request.taxId());
        store.setCurrency(request.currency());
        store.setTaxRate(request.taxRate());
        store.setPricesIncludeTax(request.pricesIncludeTax());
        store.setReceiptHeader(request.receiptHeader());
        store.setReceiptFooter(request.receiptFooter());
        store.setPaperSize(request.paperSize());
        store.setReceiptCopies(request.receiptCopies());
        store.setAutoPrintReceipt(request.autoPrintReceipt());
        store.setAutoPrintTicket(request.autoPrintTicket());
        store.setOpenDrawerOnCash(request.openDrawerOnCash());
        return storeMapper.toStoreResponse(store);
    }

    @Override
    public StoreResponse getStoreById(Long id)
    {
        return storeMapper.toStoreResponse(
                storeRepository.findById(id)
                        .orElseThrow(() -> new StoreNotFoundException(id))
        );
    }
}
