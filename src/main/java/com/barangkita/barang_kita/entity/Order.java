package com.barangkita.barang_kita.entity;

import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.*;
import lombok.Data;
import java.util.Date;

@Data
@Entity
@Table(name = "pesanan")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id_order;

    private int id_user;

    private Date tanggal_order;

    private double total_pembayaran;

    @Column(columnDefinition = "double precision default 0")
    private Double ongkos_kirim = 0.0;

    private String status = "PENDING";

    private String kurir;

    private String nomor_resi;

    @Column(columnDefinition = "TEXT")
    private String bukti_transfer;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<OrderItem> orderItems = new ArrayList<>();

    // ── Methods ──
    public void createOrder() {
        this.tanggal_order = new Date();
        System.out.println("Order #" + id_order + " created on " + tanggal_order);
    }

    public String getOrderDetails() {
        return "Order ID: " + id_order +
               " | User: " + id_user +
               " | Date: " + tanggal_order +
               " | Total: " + total_pembayaran;
    }

    // ── Getters & Setters for orderItems ──
    public List<OrderItem> getOrderItems() { return orderItems; }
    public void setOrderItems(List<OrderItem> orderItems) { this.orderItems = orderItems; }
}