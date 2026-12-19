package io.github.arthur32p.ECommerceAPI.auth.service;

import io.github.arthur32p.ECommerceAPI.auth.dto.RegisterRequestDto;
import io.github.arthur32p.ECommerceAPI.auth.dto.UserResponseDto;
import io.github.arthur32p.ECommerceAPI.auth.mapper.UserMapper;
import io.github.arthur32p.ECommerceAPI.auth.model.Role;
import io.github.arthur32p.ECommerceAPI.auth.model.User;
import io.github.arthur32p.ECommerceAPI.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    @Transactional
    public UserResponseDto register(RegisterRequestDto dto){
        if (userRepository.existsByEmail(dto.email())) {
            throw new IllegalArgumentException("Usuário já está criado");
        }

        User user = userMapper.toEntity(dto);
        user.setPassword(passwordEncoder.encode(dto.password()));
        user.setRole(Role.USER);

        User savedUser = userRepository.save(user);

        return userMapper.toResponse(savedUser);
    }

}
