package com.example.habitai;

import com.example.habitai.entity.Role;
import com.example.habitai.repository.RoleRepository;
import com.example.habitai.service.BadgeService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class HabitAiApplication {

	public static void main(String[] args) {
		SpringApplication.run(HabitAiApplication.class, args);
	}

	@Bean
	public CommandLineRunner initRoles(RoleRepository roleRepository, BadgeService badgeService) {
		return args -> {
			if (roleRepository.findByName("ROLE_USER").isEmpty()) {
				roleRepository.save(new Role(null, "ROLE_USER"));
				System.out.println("Created ROLE_USER");
			}
			if (roleRepository.findByName("ROLE_ADMIN").isEmpty()) {
				roleRepository.save(new Role(null, "ROLE_ADMIN"));
				System.out.println("Created ROLE_ADMIN");
			}
			badgeService.createPredefinedBadges();
		};
	}
}
