package com.sakuramall.server.service;

import com.sakuramall.server.domain.Address;
import com.sakuramall.server.domain.User;
import com.sakuramall.server.dto.address.AddressResponse;
import com.sakuramall.server.dto.address.AddressUpsertRequest;
import com.sakuramall.server.exception.BizException;
import com.sakuramall.server.repository.AddressRepository;
import com.sakuramall.server.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class AddressService {
    private final AddressRepository addressRepository;
    private final AuthService authService;

    public AddressService(AddressRepository addressRepository, AuthService authService) {
        this.addressRepository = addressRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> list() {
        Long userId = SecurityUtils.currentUserId();
        return addressRepository.findByUserIdOrderByIsDefaultDescUpdatedAtDesc(userId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public AddressResponse create(AddressUpsertRequest request) {
        User user = authService.getCurrentUserEntity();
        if (Boolean.TRUE.equals(request.isDefault())) {
            clearDefault(user.getId());
        }
        Address address = new Address();
        address.setUser(user);
        address.setReceiverName(request.receiverName().trim());
        address.setReceiverPhone(request.receiverPhone().trim());
        address.setDetail(request.detail().trim());
        address.setIsDefault(Boolean.TRUE.equals(request.isDefault()));
        addressRepository.save(address);
        return toResponse(address);
    }

    @Transactional
    public AddressResponse update(Long id, AddressUpsertRequest request) {
        Long userId = SecurityUtils.currentUserId();
        Address address = addressRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BizException(4042, "收货地址不存在"));
        if (Boolean.TRUE.equals(request.isDefault())) {
            clearDefault(userId);
        }
        address.setReceiverName(request.receiverName().trim());
        address.setReceiverPhone(request.receiverPhone().trim());
        address.setDetail(request.detail().trim());
        address.setIsDefault(Boolean.TRUE.equals(request.isDefault()));
        addressRepository.save(address);
        return toResponse(address);
    }

    @Transactional
    public void delete(Long id) {
        Long userId = SecurityUtils.currentUserId();
        Address address = addressRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BizException(4042, "收货地址不存在"));
        addressRepository.delete(Objects.requireNonNull(address));
    }

    public Address findByIdForCurrentUser(Long id) {
        Long userId = SecurityUtils.currentUserId();
        return addressRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BizException(4042, "收货地址不存在"));
    }

    private void clearDefault(Long userId) {
        List<Address> list = addressRepository.findByUserIdOrderByIsDefaultDescUpdatedAtDesc(userId);
        for (Address item : list) {
            if (Boolean.TRUE.equals(item.getIsDefault())) {
                item.setIsDefault(false);
                addressRepository.save(item);
            }
        }
    }

    private AddressResponse toResponse(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getReceiverName(),
                address.getReceiverPhone(),
                address.getDetail(),
                address.getIsDefault()
        );
    }
}
