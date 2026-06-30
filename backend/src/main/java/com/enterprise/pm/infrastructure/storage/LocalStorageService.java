package com.enterprise.pm.infrastructure.storage;

import com.enterprise.pm.core.service.StorageService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.UUID;

@Service
@Slf4j
public class LocalStorageService implements StorageService {

    private final Path rootLocation = Paths.get("./storage");

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(rootLocation);
            log.info("Répertoire de stockage local initialisé à : {}", rootLocation.toAbsolutePath());
        } catch (IOException e) {
            throw new RuntimeException("Impossible d'initialiser le stockage local", e);
        }
    }

    @Override
    public String store(MultipartFile file, String folder) {
        try {
            if (file.isEmpty()) {
                throw new IllegalArgumentException("Impossible de stocker un fichier vide");
            }
            
            Path folderPath = this.rootLocation.resolve(folder);
            Files.createDirectories(folderPath);

            String originalFilename = file.getOriginalFilename();
            String cleanFilename = originalFilename != null ? originalFilename.replaceAll("[^a-zA-Z0-9.-]", "_") : "unnamed";
            String uniqueFilename = UUID.randomUUID().toString() + "_" + cleanFilename;
            
            Path destinationFile = folderPath.resolve(Paths.get(uniqueFilename))
                    .normalize().toAbsolutePath();
            
            if (!destinationFile.getParent().equals(folderPath.toAbsolutePath())) {
                throw new IllegalArgumentException("Impossible de stocker le fichier en dehors du répertoire cible");
            }

            Files.copy(file.getInputStream(), destinationFile, StandardCopyOption.REPLACE_EXISTING);
            
            String storageKey = folder + "/" + uniqueFilename;
            log.info("Fichier stocké avec succès. Clé : {}", storageKey);
            return storageKey;
        } catch (IOException e) {
            throw new RuntimeException("Échec du stockage du fichier", e);
        }
    }

    @Override
    public Resource loadAsResource(String storageKey) {
        try {
            Path file = rootLocation.resolve(storageKey).normalize();
            Resource resource = new UrlResource(file.toUri());
            if (resource.exists() || resource.isReadable()) {
                return resource;
            } else {
                throw new RuntimeException("Impossible de lire le fichier : " + storageKey);
            }
        } catch (MalformedURLException e) {
            throw new RuntimeException("Impossible de lire le fichier : " + storageKey, e);
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            Path file = rootLocation.resolve(storageKey).normalize();
            Files.deleteIfExists(file);
            log.info("Fichier supprimé du stockage local : {}", storageKey);
        } catch (IOException e) {
            log.error("Erreur lors de la suppression du fichier : {}", storageKey, e);
        }
    }
}
