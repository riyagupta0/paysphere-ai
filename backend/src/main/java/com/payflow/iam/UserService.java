package com.payflow.iam;

import com.payflow.common.dto.PageResponse;
import com.payflow.iam.dto.UserSummary;
import com.payflow.iam.repository.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserSummary> list(Pageable pageable) {
        var page = userRepository.findAll(pageable);
        return PageResponse.from(page, page.map(UserSummary::from).getContent());
    }
}
