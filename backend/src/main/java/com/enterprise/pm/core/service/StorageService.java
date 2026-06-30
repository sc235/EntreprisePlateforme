package com.enterprise.pm.core.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface StorageService {
    String store(MultipartFile file, String folder);
    Resource loadAsResource(String storageKey);
    void delete(String storageKey);
}
