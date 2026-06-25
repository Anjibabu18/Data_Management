package com.adtms.backend.service;

import com.adtms.backend.entity.Notification;
import com.adtms.backend.entity.Product;
import com.adtms.backend.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    public List<Notification> getUnreadNotifications() {
        return notificationRepository.findByIsReadFalseOrderByCreatedAtDesc();
    }

    public List<Notification> getAllNotifications() {
        return notificationRepository.findAllByOrderByCreatedAtDesc();
    }

    public long getUnreadCount() {
        return notificationRepository.countByIsReadFalse();
    }

    public void markAsRead(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found: " + id));
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    public void markAllAsRead() {
        List<Notification> unread = notificationRepository.findByIsReadFalseOrderByCreatedAtDesc();
        for (Notification n : unread) {
            n.setIsRead(true);
        }
        notificationRepository.saveAll(unread);
    }

    public void createLowStockAlert(Product product) {
        String title = "Low Stock Alert: " + product.getName();
        String message = String.format("Product '%s' (Code: %s) has reached low stock. Current level: %s %s (Threshold: %s %s).",
                product.getName(), product.getProductCode(), product.getCurrentStock(), product.getUnit(),
                product.getMinimumStockAlert(), product.getUnit());

        Notification alert = Notification.builder()
                .title(title)
                .message(message)
                .type("LOW_STOCK")
                .isRead(false)
                .build();
        notificationRepository.save(alert);
    }

    public void createPendingPaymentAlert(String name, String type, java.math.BigDecimal amount) {
        String title = "Pending Payment Alert: " + name;
        String message = String.format("Outstanding %s balance for '%s' is high: Rs. %s.",
                "RECEIVABLE".equals(type) ? "Receivable (Customer)" : "Payable (Supplier)", name, amount.toString());

        Notification alert = Notification.builder()
                .title(title)
                .message(message)
                .type("PENDING_PAYMENT")
                .isRead(false)
                .build();
        notificationRepository.save(alert);
    }
}
