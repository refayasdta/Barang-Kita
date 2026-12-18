package com.barangkita.barang_kita.repository;

import com.barangkita.barang_kita.entity.ShippingCacheEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ShippingCacheRepository extends JpaRepository<ShippingCacheEntry, String> {
}
