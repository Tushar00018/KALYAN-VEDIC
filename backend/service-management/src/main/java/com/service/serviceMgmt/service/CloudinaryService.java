package com.service.serviceMgmt.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private static final String FOLDER = "KALYAN-VEDIC/services/";
    private static final String SECURE_URL = "secure_url";

    private final Cloudinary cloudinary;

    public String uploadImage(MultipartFile file) throws IOException {
        Map response = cloudinary.uploader().upload(
                file.getBytes(),
                ObjectUtils.asMap(
                        "folder", FOLDER
                )
        );

        return response.get(SECURE_URL).toString();
    }
}
