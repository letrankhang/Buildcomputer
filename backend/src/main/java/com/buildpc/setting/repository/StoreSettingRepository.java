package com.buildpc.setting.repository;

import com.buildpc.setting.entity.StoreSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreSettingRepository extends JpaRepository<StoreSetting, Integer> {
}
