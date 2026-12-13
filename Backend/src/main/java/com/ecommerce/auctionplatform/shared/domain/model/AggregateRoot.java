package com.ecommerce.auctionplatform.shared.domain.model;

import com.ecommerce.auctionplatform.shared.domain.event.DomainEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class cho tất cả Aggregate Roots trong hệ thống.
 * Chịu trách nhiệm quản lý lifecycle của Domain Events (tích lũy và phát xạ).
 */
public abstract class AggregateRoot {

    private final List<DomainEvent> domainEvents = new ArrayList<>();

    /**
     * Ghi nhận một sự kiện nghiệp vụ đã xảy ra bên trong Aggregate.
     */
    protected void addDomainEvent(DomainEvent event) {
        if (event != null) {
            this.domainEvents.add(event);
        }
    }

    /**
     * Trích xuất tất cả các sự kiện đã xảy ra và làm sạch queue.
     * Hàm này được gọi bởi Application Service trước khi lưu vào DB hoặc ngay sau đó.
     */
    public List<DomainEvent> pullDomainEvents() {
        List<DomainEvent> events = Collections.unmodifiableList(new ArrayList<>(this.domainEvents));
        this.domainEvents.clear();
        return events;
    }

    /**
     * Lấy danh sách sự kiện hiện tại (chỉ read-only, không xóa).
     */
    public List<DomainEvent> getDomainEvents() {
        return Collections.unmodifiableList(this.domainEvents);
    }
}
