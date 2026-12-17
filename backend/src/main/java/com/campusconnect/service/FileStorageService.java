package com.campusconnect.service;

import com.campusconnect.config.AppProperties;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ResourceNotFoundException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> RESUME_EXTENSIONS = Set.of("pdf", "doc", "docx");
    private static final Set<String> RESUME_CONTENT_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");
    private static final Set<String> IMAGE_CONTENT_TYPES = Set.of(
            "image/png", "image/jpeg", "image/jpg", "image/webp"
    );

    private static final Set<String> CERTIFICATE_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg");
    private static final Set<String> CERTIFICATE_CONTENT_TYPES = Set.of(
            "application/pdf", "image/png", "image/jpeg", "image/jpg"
    );

    private static final long MAX_RESUME_BYTES = 5L * 1024 * 1024;
    private static final long MAX_IMAGE_BYTES = 2L * 1024 * 1024;
    private static final long MAX_CERT_BYTES = 5L * 1024 * 1024;

    private final Path uploadRoot;

    public FileStorageService(AppProperties appProperties) {
        this.uploadRoot = Paths.get(appProperties.getUpload().getDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize upload directory", ex);
        }
    }

    public StoredFile storeResume(MultipartFile file) {
        return storeValidated(file, "resumes", RESUME_EXTENSIONS, RESUME_CONTENT_TYPES, MAX_RESUME_BYTES, "Resume");
    }

    public StoredFile storeImage(MultipartFile file, String folder) {
        return storeValidated(file, folder, IMAGE_EXTENSIONS, IMAGE_CONTENT_TYPES, MAX_IMAGE_BYTES, "Image");
    }

    public StoredFile storeCertificate(MultipartFile file) {
        return storeValidated(file, "certificates", CERTIFICATE_EXTENSIONS, CERTIFICATE_CONTENT_TYPES, MAX_CERT_BYTES, "Certificate");
    }

    public Resource loadAsResource(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            throw new ResourceNotFoundException("File not found");
        }
        Path target = uploadRoot.resolve(relativePath).normalize();
        if (!target.startsWith(uploadRoot) || !Files.exists(target)) {
            throw new ResourceNotFoundException("File not found");
        }
        try {
            Resource resource = new UrlResource(target.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("File not readable");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Invalid file path");
        }
    }

    public void deleteIfExists(String relativePath) {
        if (!StringUtils.hasText(relativePath)) return;
        try {
            Path target = uploadRoot.resolve(relativePath).normalize();
            if (target.startsWith(uploadRoot)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
        }
    }

    private StoredFile storeValidated(
            MultipartFile file,
            String subfolder,
            Set<String> allowedExtensions,
            Set<String> allowedMimeTypes,
            long maxBytes,
            String label
    ) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException(label + " file cannot be empty");
        }
        if (file.getSize() > maxBytes) {
            throw new BadRequestException(label + " file exceeds maximum size of " + (maxBytes / (1024 * 1024)) + " MB");
        }

        String originalName = StringUtils.cleanPath(file.getOriginalFilename() == null ? "file" : file.getOriginalFilename());
        if (originalName.contains("..")) {
            throw new BadRequestException("Invalid filename");
        }

        String ext = getExtension(originalName);
        if (!allowedExtensions.contains(ext)) {
            throw new BadRequestException(label + " must be one of: " + String.join(", ", allowedExtensions));
        }

        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!allowedMimeTypes.contains(contentType)) {
            throw new BadRequestException("Unsupported " + label.toLowerCase(Locale.ROOT) + " content type: " + contentType);
        }

        validateMagicBytes(file, ext, label);

        String storedName = UUID.randomUUID() + "." + ext;
        Path dir = uploadRoot.resolve(subfolder).normalize();
        if (!dir.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid upload path");
        }

        try {
            Files.createDirectories(dir);
            Path destination = dir.resolve(storedName).normalize();
            if (!destination.startsWith(dir)) {
                throw new BadRequestException("Invalid destination path");
            }
            try (InputStream is = file.getInputStream()) {
                Files.copy(is, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            String relativePath = subfolder + "/" + storedName;
            return new StoredFile(originalName, storedName, relativePath, contentType, file.getSize());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store " + label.toLowerCase(Locale.ROOT), ex);
        }
    }

    private void validateMagicBytes(MultipartFile file, String ext, String label) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = is.readNBytes(8);
            if ("pdf".equals(ext)) {
                if (header.length < 4 || header[0] != '%' || header[1] != 'P' || header[2] != 'D' || header[3] != 'F') {
                    throw new BadRequestException(label + " is not a valid PDF file");
                }
            } else if ("png".equals(ext)) {
                if (header.length < 4 || (header[0] & 0xFF) != 0x89 || header[1] != 'P' || header[2] != 'N' || header[3] != 'G') {
                    throw new BadRequestException(label + " is not a valid PNG image");
                }
            } else if ("jpg".equals(ext) || "jpeg".equals(ext)) {
                if (header.length < 2 || (header[0] & 0xFF) != 0xFF || (header[1] & 0xFF) != 0xD8) {
                    throw new BadRequestException(label + " is not a valid JPEG image");
                }
            }
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded " + label.toLowerCase(Locale.ROOT));
        }
    }

    private String getExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) return "";
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    public record StoredFile(
            String originalFileName,
            String storedFileName,
            String relativePath,
            String contentType,
            long fileSize
    ) {}
}
