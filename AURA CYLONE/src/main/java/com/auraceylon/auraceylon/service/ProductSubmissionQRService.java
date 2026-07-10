package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.FarmerProfile;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.config.UploadPaths;
import com.auraceylon.auraceylon.repository.ProductSubmissionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class ProductSubmissionQRService {

    @Autowired private ProductSubmissionRepository submissionRepository;
    @Autowired private FarmerService farmerService;
    @Autowired private ObjectMapper objectMapper;

    private static final String QR_URL_PREFIX = "/uploads/product-qr/";
    private static final String BASE_URL      = "http://localhost:8080/trace/submission/";

    /**
     * Ensures the submission has a unique trace code + QR image embedding
     * farmer details and submission metadata. Safe to call multiple times.
     */
    public ProductSubmission ensureQrFor(ProductSubmission submission) {
        if (submission == null) return null;
        if (submission.getId() == null) {
            throw new IllegalArgumentException("Submission must be persisted (id required) before generating QR");
        }

        boolean needsTrace = submission.getTraceCode() == null || submission.getTraceCode().isBlank();
        boolean needsQr    = submission.getQrCodePath() == null || submission.getQrCodePath().isBlank();
        if (!needsTrace && !needsQr) return submission;

        if (needsTrace) {
            String year = String.valueOf(LocalDateTime.now().getYear());
            submission.setTraceCode(String.format("SUB-%s-%06d", year, submission.getId()));
        }

        if (needsQr) {
            String qrPath = generateQrPng(submission);
            submission.setQrCodePath(qrPath);
        }

        return submissionRepository.save(submission);
    }

    private String generateQrPng(ProductSubmission submission) {
        try {
            Path dir = UploadPaths.staticUploadsRoot().resolve("product-qr").normalize();
            Files.createDirectories(dir);

            // QR should be scannable by the in-app scanner and open a trace page.
            // The trace page renders all product + farmer details.
            String payload = BASE_URL + submission.getTraceCode();
            String filename = submission.getTraceCode() + ".png";

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(payload, BarcodeFormat.QR_CODE, 360, 360);
            MatrixToImageWriter.writeToPath(matrix, "PNG", dir.resolve(filename));

            return QR_URL_PREFIX + filename;
        } catch (WriterException | IOException e) {
            System.err.println("Failed to generate submission QR for id=" + submission.getId() + ": " + e.getMessage());
            return null;
        }
    }

    private String buildPayloadJson(ProductSubmission s) throws IOException {
        User f = s.getFarmer();
        FarmerProfile profile = (f != null) ? farmerService.getProfile(f).orElse(null) : null;

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("type", "AURA_PRODUCT_SUBMISSION");
        root.put("traceCode", s.getTraceCode());
        root.put("submittedAt", s.getCreatedAt() != null ? s.getCreatedAt().toString() : null);

        Map<String, Object> product = new LinkedHashMap<>();
        product.put("spiceName", s.getSpiceName());
        product.put("category", s.getCategory());
        product.put("description", s.getDescription());
        product.put("uniqueBenefits", s.getUniqueBenefits());
        product.put("quantityKg", s.getQuantityKg());
        product.put("pricePerKg", s.getPricePerKg());
        product.put("harvestDate", s.getHarvestDate() != null ? s.getHarvestDate().toString() : null);
        product.put("expiryDate", s.getExpiryDate() != null ? s.getExpiryDate().toString() : null);
        product.put("region", s.getRegion());
        product.put("status", s.getStatus() != null ? s.getStatus().name() : null);
        root.put("product", product);

        Map<String, Object> farmer = new LinkedHashMap<>();
        farmer.put("farmerCode", f != null ? f.getFarmerCode() : null);
        farmer.put("fullName", f != null ? f.getFullName() : null);
        farmer.put("email", f != null ? f.getEmail() : null);
        farmer.put("isVerified", f != null ? f.getIsVerified() : null);
        if (profile != null) {
            farmer.put("phone", profile.getPhone());
            farmer.put("region", profile.getRegion());
            farmer.put("farmName", profile.getFarmName());
            farmer.put("farmingSince", profile.getFarmingSince());
            farmer.put("farmSizeAcres", profile.getFarmSizeAcres());
            farmer.put("specialitySpices", profile.getSpecialitySpices());
        }
        root.put("farmer", farmer);

        return objectMapper.writeValueAsString(root);
    }
}

