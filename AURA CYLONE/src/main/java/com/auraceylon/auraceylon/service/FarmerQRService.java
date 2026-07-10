package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.config.UploadPaths;
import com.auraceylon.auraceylon.repository.UserRepository;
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

@Service
public class FarmerQRService {

    @Autowired private UserRepository userRepository;

    private static final String QR_URL_PREFIX = "/uploads/farmer-qr/";
    private static final String BASE_URL      = "http://localhost:8080/farmer/public/";

    /**
     * Ensures the QR PNG exists for the farmer's current farmerCode.
     * Does not change farmerCode (safe to call on every dashboard load).
     */
    public void ensureFarmerQrExists(User farmer) {
        if (farmer == null) return;
        if (farmer.getFarmerCode() == null || farmer.getFarmerCode().isBlank()) {
            // If the record predates farmerCode creation, generate it once.
            generateFarmerQR(farmer);
            return;
        }
        try {
            String farmerCode = farmer.getFarmerCode().trim();
            Path dir = UploadPaths.staticUploadsRoot().resolve("farmer-qr").normalize();
            Files.createDirectories(dir);
            Path png = dir.resolve(farmerCode + ".png").normalize();
            if (Files.isRegularFile(png)) {
                // Path exists; just ensure qrCodePath is set
                if (farmer.getQrCodePath() == null || farmer.getQrCodePath().isBlank()) {
                    farmer.setQrCodePath(QR_URL_PREFIX + farmerCode + ".png");
                    userRepository.save(farmer);
                }
                return;
            }
            // Recreate the PNG for the existing code
            String profileUrl = BASE_URL + farmerCode;
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(profileUrl, BarcodeFormat.QR_CODE, 300, 300);
            MatrixToImageWriter.writeToPath(matrix, "PNG", png);

            farmer.setQrCodePath(QR_URL_PREFIX + farmerCode + ".png");
            userRepository.save(farmer);
        } catch (Exception e) {
            System.err.println("Failed to ensure farmer QR exists for: " + farmer.getEmail());
        }
    }

    // ── Called right after a FARMER registers ──
    // Generates: FAR-2026-001 code + QR PNG linking to their live public profile
    public void generateFarmerQR(User farmer) {
        try {
            // 1. Generate unique farmer code
            long count = userRepository.countByRole(User.Role.FARMER);
            String year = String.valueOf(LocalDateTime.now().getYear());
            String farmerCode = (farmer.getFarmerCode() != null && !farmer.getFarmerCode().isBlank())
                    ? farmer.getFarmerCode().trim()
                    : String.format("FAR-%s-%03d", year, count);

            // 2. QR encodes the farmer's live public profile URL
            String profileUrl = BASE_URL + farmerCode;

            // 3. Generate QR PNG using ZXing (same library as batch QR)
            Path dir = UploadPaths.staticUploadsRoot().resolve("farmer-qr").normalize();
            Files.createDirectories(dir);
            String filename = farmerCode + ".png";

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(profileUrl, BarcodeFormat.QR_CODE, 300, 300);
            MatrixToImageWriter.writeToPath(matrix, "PNG", dir.resolve(filename));

            // 4. Save farmer code + QR path to user record
            farmer.setFarmerCode(farmerCode);
            farmer.setQrCodePath(QR_URL_PREFIX + filename);
            userRepository.save(farmer);

        } catch (WriterException | IOException e) {
            // Don't block registration if QR fails — log and continue
            System.err.println("Failed to generate farmer QR for: " + farmer.getEmail());
        }
    }

    // ── Called when admin verifies a farmer (marks as verified) ──
    public void verifyFarmer(User farmer) {
        farmer.setIsVerified(true);
        userRepository.save(farmer);
    }
}