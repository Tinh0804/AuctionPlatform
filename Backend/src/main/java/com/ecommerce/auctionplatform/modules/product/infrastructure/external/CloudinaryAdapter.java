package com.ecommerce.auctionplatform.modules.product.infrastructure.external;

import com.cloudinary.Cloudinary;
import com.ecommerce.auctionplatform.config.properties.CloudinaryProperties;
import com.ecommerce.auctionplatform.shared.application.model.FileContent;
import com.ecommerce.auctionplatform.shared.application.port.out.FileStoragePort;
import com.ecommerce.auctionplatform.shared.application.exception.FileStorageException;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CloudinaryAdapter implements FileStoragePort {

    Cloudinary cloudinary;
    CloudinaryProperties cloudinaryProperties;

    @Override
    public String uploadFile(FileContent file, String folderName) {
        return uploadFile(file, folderName, null);
    }

    @Override
    public String uploadFile(FileContent file, String folderName, Map<String, Object> extraOptions) {
        try {
            String prefix = cloudinaryProperties.folderPrefix();
            String targetFolder = folderName.startsWith(prefix) ? folderName : prefix + "/" + folderName;
            java.util.Map<String, Object> options = new java.util.HashMap<>();
            options.put("folder", targetFolder);
            options.put("public_id", java.util.UUID.randomUUID().toString());
            if (extraOptions != null) {
                options.putAll(extraOptions);
            }
            Map uploadResult = cloudinary.uploader().upload(file.bytes(), options);
            return uploadResult.get("secure_url").toString();
        } catch (IOException e) {
            log.error("Error uploading file to Cloudinary", e);
            throw new FileStorageException("Failed to upload file to Cloudinary", e);
        }
    }
}
