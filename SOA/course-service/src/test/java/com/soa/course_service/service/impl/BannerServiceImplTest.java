package com.soa.course_service.service.impl;

import com.soa.course_service.config.UploadStorage;
import com.soa.course_service.entity.Banner;
import com.soa.course_service.repository.BannerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BannerServiceImplTest {

    @Mock
    private BannerRepository bannerRepository;

    @TempDir
    Path tempDir;

    private BannerServiceImpl bannerService;

    @BeforeEach
    void setUp() {
        bannerService = new BannerServiceImpl(bannerRepository, new UploadStorage(tempDir.toString()));
    }

    @Test
    void getActiveBanner_whenPresent_returnsBanner() {
        Banner b = new Banner();
        b.setId(1L);
        b.setIsActive(true);
        when(bannerRepository.findByIsActiveTrue()).thenReturn(Optional.of(b));

        assertEquals(1L, bannerService.getActiveBanner().getId());
    }

    @Test
    void getActiveBanner_whenNone_returnsNull() {
        when(bannerRepository.findByIsActiveTrue()).thenReturn(Optional.empty());
        assertNull(bannerService.getActiveBanner());
    }

    @Test
    void createBanner_withImage_savesInactiveBannerAndImage() throws IOException {
        MockMultipartFile image = new MockMultipartFile("image", "hero.jpg", "image/jpeg", "img".getBytes());
        when(bannerRepository.save(any(Banner.class))).thenAnswer(inv -> inv.getArgument(0));

        Banner saved = bannerService.createBanner("Sale", "50% Off", "Join", "/courses", image);

        assertEquals("Sale", saved.getTitle());
        assertFalse(saved.getIsActive());
        assertNotNull(saved.getImageUrl());
        assertTrue(saved.getImageUrl().startsWith("/images/"));
    }

    @Test
    void activateBanner_disablesAllAndEnablesTarget() {
        Banner b = new Banner();
        b.setId(2L);
        b.setIsActive(false);
        when(bannerRepository.findById(2L)).thenReturn(Optional.of(b));

        bannerService.activateBanner(2L);

        verify(bannerRepository).disableAllBanners();
        assertTrue(b.getIsActive());
        verify(bannerRepository).save(b);
    }

    @Test
    void activateBanner_notFound_throwsRuntimeException() {
        when(bannerRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> bannerService.activateBanner(99L));
    }

    @Test
    void getAllAndDeleteBanner_delegatesToRepository() {
        when(bannerRepository.findAll()).thenReturn(List.of(new Banner()));
        assertEquals(1, bannerService.getAllBanners().size());

        bannerService.deleteBanner(1L);
        verify(bannerRepository).deleteById(1L);
    }
}
