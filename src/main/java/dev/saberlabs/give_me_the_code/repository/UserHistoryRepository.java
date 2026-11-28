package dev.saberlabs.give_me_the_code.repository;

import dev.saberlabs.give_me_the_code.model.User;
import dev.saberlabs.give_me_the_code.model.UserHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserHistoryRepository extends JpaRepository<UserHistory, Long> {

    Page<UserHistory> findByUser(User user, Pageable pageable);

    long countByUser(User user);

    long countByUserAndSuccessTrue(User user);
}
