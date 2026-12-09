package com.example.tts_in_spring.banner;

import com.example.tts_in_spring.banner.dto.CloudinaryUploadResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Component
@RequiredArgsConstructor
@Slf4j
public class CloudinaryTransactionHelper {
    private final CloudinaryService cloudinaryService;

    /** Deletes the image only once the surrounding transaction has committed. */
    public void deleteAfterCommit(String cloudinaryId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                safeDelete(cloudinaryId);
            }
        });
    }

    /** Uploads now; if the surrounding transaction rolls back, removes the uploaded image. */
    public CloudinaryUploadResponse uploadWithRollbackCleanup(MultipartFile file) {
        CloudinaryUploadResponse upload = cloudinaryService.upload(file);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    safeDelete(upload.cloudinaryId());
                }
            }
        });
        return upload;
    }

    private void safeDelete(String cloudinaryId) {
        try {
            cloudinaryService.delete(cloudinaryId);
        } catch (Exception e) {
            // The DB is already consistent; the worst case is an orphaned image.
            log.warn("Failed to delete Cloudinary image {}", cloudinaryId, e);
        }
    }
}