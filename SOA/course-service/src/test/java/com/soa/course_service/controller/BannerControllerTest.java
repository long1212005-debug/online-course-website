package com.soa.course_service.controller;

import com.soa.course_service.entity.Banner;
import com.soa.course_service.service.impl.BannerServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BannerControllerTest {

    @Mock
    private BannerServiceImpl bannerService;

    @InjectMocks
    private BannerController bannerController;

    @Test
    void getActive_whenNull_returns204() {
        when(bannerService.getActiveBanner()).thenReturn(null);
        ResponseEntity<Banner> res = bannerController.getActive();
        assertEquals(HttpStatus.NO_CONTENT, res.getStatusCode());
    }

    @Test
    void getActive_whenPresent_returns200() {
        Banner b = new Banner();
        b.setId(1L);
        when(bannerService.getActiveBanner()).thenReturn(b);

        ResponseEntity<Banner> res = bannerController.getActive();
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(1L, res.getBody().getId());
    }

    @Test
    void getAllActivateDelete_delegatesToService() {
        when(bannerService.getAllBanners()).thenReturn(List.of(new Banner()));
        assertEquals(1, bannerController.getAll().getBody().size());

        assertEquals(HttpStatus.OK, bannerController.activate(2L).getStatusCode());
        verify(bannerService).activateBanner(2L);

        assertEquals(HttpStatus.NO_CONTENT, bannerController.delete(2L).getStatusCode());
        verify(bannerService).deleteBanner(2L);
    }
}
