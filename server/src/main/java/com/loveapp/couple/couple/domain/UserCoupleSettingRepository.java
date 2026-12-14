package com.loveapp.couple.couple.domain;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserCoupleSettingRepository
        extends JpaRepository<UserCoupleSetting, UserCoupleSetting.Pk> {
}
