package com.jichi.voiceshopping.service;

import com.jichi.voiceshopping.entity.OrderEntity;
import com.jichi.voiceshopping.repository.OrderRepository;
import com.jichi.voiceshopping.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepo;
    private final CurrentUser currentUser;

    /** 我的某一笔订单详情；查不到或不是自己的，一律 404 不泄露存在性 */
    public OrderEntity getForUser(Long orderId) {
        return orderRepo.findByIdAndUserId(orderId, currentUser.id())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "订单不存在或无权访问"));
    }

    /** 我的所有订单（按时间倒序） */
    public List<OrderEntity> listMine() {
        return orderRepo.findByUserIdOrderByCreatedAtDesc(currentUser.id());
    }

    /**
     * 商家后台查自家订单。本节先允许"传什么查什么"，
     * 真正的商家身份鉴权后续再补。
     */
    public List<OrderEntity> listForMerchant(Long merchantId) {
        return orderRepo.findByMerchantIdOrderByCreatedAtDesc(merchantId);
    }
}