package com.example.tts_in_spring.banner;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.example.tts_in_spring.banner.dto.CloudinaryUploadResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
public class CloudinaryService {

    private final Cloudinary cloudinary;

    public CloudinaryService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public CloudinaryUploadResponse upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "An image file is required"
            );
        }

        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "banners",
                            "resource_type", "image"
                    )
            );

            String cloudinaryId =
                    (String) result.get("public_id");

            String url =
                    (String) result.get("secure_url");

            if (cloudinaryId == null || url == null) {
                throw new IllegalStateException(
                        "Cloudinary returned an incomplete upload response"
                );
            }

            return new CloudinaryUploadResponse(
                    cloudinaryId,
                    url
            );

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to upload image to Cloudinary",
                    e
            );
        }
    }

    public void delete(String cloudinaryId) {
        try {
            cloudinary.uploader().destroy(
                    cloudinaryId,
                    ObjectUtils.asMap(
                            "resource_type", "image",
                            "invalidate", true
                    )
            );

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to delete image from Cloudinary",
                    e
            );
        }
    }
}