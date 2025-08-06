package com.inspur.edp.cef.repository.repo;

import org.springframework.context.annotation.Bean;

/**
 * @author: wangmj
 * @date: 2025/3/25
 * @Description:
 **/
public class BefRepositoryConfig {
    @Bean("com.inspur.edp.cef.repository.repo.BefRepositoryImpl.BefRepositoryImpl")
    public BefRepositoryImpl getBefRepository() {
        return new BefRepositoryImpl();
    }
}
