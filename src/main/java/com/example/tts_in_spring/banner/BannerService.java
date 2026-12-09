package com.example.tts_in_spring.banner;

import com.example.tts_in_spring.banner.dto.*;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.post.Post;
import com.example.tts_in_spring.post.PostFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class BannerService {
    private final BannerRepository bannerRepository;
    private final BannerMapper bannerMapper;
    private final BannerFinder bannerFinder;
    private final PostFinder postFinder;
    private final CloudinaryService cloudinaryService;
    private final CloudinaryTransactionHelper cloudinaryTransactionHelper;

    @Transactional(readOnly = true)
    public BannerResponse getById(Long id) {
        Banner banner = bannerFinder.getBannerOrThrow(id);
        return bannerMapper.toResponse(banner);
    }

    @Transactional
    public BannerResponseLite create(
            BannerRequest request,
            MultipartFile file,
            Long userId
    ) {
        Post post = postFinder.getPostOrThrow(request.postId());
        postFinder.assertHost(post, userId);

        if (post.getBanner() != null) {
            throw new ConflictException("A banner already exists for this post. Please submit an update request");
        }

        CloudinaryUploadResponse upload = cloudinaryService.upload(file);

        String name = "Post " + post.getId() + " Banner";

        String caption = request.caption() == null
                ? null
                : request.caption().trim();

        String alternativeText = request.alternativeText() == null
                ? null
                : request.alternativeText().trim();

        Banner newBanner = bannerMapper.toEntity(request);

        newBanner.setCaption(caption);
        newBanner.setAlternativeText(alternativeText);

        newBanner.setCloudinaryId(upload.cloudinaryId());
        newBanner.setUrl(upload.url());

        newBanner.setPost(post);

        Banner savedBanner = bannerRepository.save(newBanner);

        return bannerMapper.toResponseLite(savedBanner);
    }

    @Transactional
    public BannerResponseLite update(
            Long id,
            BannerUpdateRequest request,
            Long userId,
            MultipartFile file
    ) {
        Banner banner = bannerFinder.getBannerOrThrow(id);
        postFinder.assertHost(banner.getPost(), userId);

        String oldCloudinaryId = banner.getCloudinaryId();
        CloudinaryUploadResponse upload = cloudinaryTransactionHelper.uploadWithRollbackCleanup(file);

        String name = "Post " + banner.getPost().getId() + " Banner";

        String caption = request.caption() == null
                ? null
                : request.caption().trim();

        String alternativeText = request.alternativeText() == null
                ? null
                : request.alternativeText().trim();

        bannerMapper.updateEntity(new BannerUpdateRecord(name, caption, alternativeText, upload.url(), upload.cloudinaryId()), banner);

        cloudinaryTransactionHelper.deleteAfterCommit(oldCloudinaryId);

        return bannerMapper.toResponseLite(banner);
    }

    @Transactional
    public BannerResponseLite update(Long id, BannerUpdateRequest request, Long userId) {
        Banner banner = bannerFinder.getBannerOrThrow(id);
        postFinder.assertHost(banner.getPost(), userId);

        String caption = request.caption() == null
                ? null
                : request.caption().trim();

        String alternativeText = request.alternativeText() == null
                ? null
                : request.alternativeText().trim();

        bannerMapper.updateEntityNoFile(new BannerUpdateRequest(caption, alternativeText), banner);

        return bannerMapper.toResponseLite(banner);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Banner banner = bannerFinder.getBannerOrThrow(id);
        bannerFinder.assertAuthorOrAdmin(banner, userId);

        String cloudinaryId = banner.getCloudinaryId();
        banner.getPost().setBanner(null);
        bannerRepository.delete(banner);

        cloudinaryTransactionHelper.deleteAfterCommit(cloudinaryId);
    }
}
