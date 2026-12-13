package com.mwus.service;

import com.mwus.repository.UserRepository;
import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/** Produces friendly anonymous names such as "Calm-Otter-4821". */
@Component
public class AliasGenerator {
    private static final String[] ADJECTIVES = {"Calm", "Brave", "Gentle", "Quiet", "Kind", "Bright", "Steady", "Warm", "Hopeful", "Patient"};
    private static final String[] ANIMALS = {"Otter", "Heron", "Fox", "Panda", "Owl", "Robin", "Koala", "Dove", "Lynx", "Finch"};
    private final SecureRandom random = new SecureRandom();
    private final UserRepository users;

    public AliasGenerator(UserRepository users) { this.users = users; }

    public String next() {
        for (int i = 0; i < 20; i++) {
            String alias = ADJECTIVES[random.nextInt(ADJECTIVES.length)] + "-"
                    + ANIMALS[random.nextInt(ANIMALS.length)] + "-" + (1000 + random.nextInt(9000));
            if (!users.existsByAnonymousAlias(alias)) return alias;
        }
        return "Member-" + System.nanoTime();
    }
}
