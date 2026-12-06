package com.govind.wallet.config;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.govind.wallet.entity.User;
import com.govind.wallet.entity.Wallet;
import com.govind.wallet.repository.UserRepository;
import com.govind.wallet.repository.WalletRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Creates a few demo users with empty wallets on first start,
 * so transfers can be tested without a signup flow.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        List<User> users = userRepository.saveAll(List.of(
                new User("Govind", "govind@mywallet.com"),
                new User("Rahul", "rahul@mywallet.com"),
                new User("Priya", "priya@mywallet.com")));

        users.forEach(user -> walletRepository.save(new Wallet(user)));
        log.info("Seeded {} demo users", users.size());
    }
}
