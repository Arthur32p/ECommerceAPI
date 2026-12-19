package io.github.arthur32p.ECommerceAPI.produto.service;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {
    String uploadFile(MultipartFile file);
}