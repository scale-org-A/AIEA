package com.eduaudit.be.common.util;

import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Set;

@Component
public class FileValidator {

    // API 명세서 기준: .webm, .mp3, .m4a 만 허용
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("mp3", "m4a", "webm");
    private static final long DEFAULT_MAX_FILE_SIZE = 10L * 1024 * 1024; // 10MB
    private static final String DEFAULT_MAX_FILE_SIZE_MESSAGE = "파일 크기가 10MB를 초과했습니다.";

    // Magic bytes
    private static final byte[] MP3_MAGIC  = {(byte) 0xFF, (byte) 0xFB};
    private static final byte[] MP3_ID3    = {0x49, 0x44, 0x33};
    private static final byte[] MP4_FTYP   = {0x66, 0x74, 0x79, 0x70}; // offset 4
    private static final byte[] WAV_MAGIC  = {0x52, 0x49, 0x46, 0x46}; // "RIFF"
    private static final byte[] WEBM_MAGIC = {0x1A, 0x45, (byte) 0xDF, (byte) 0xA3};

    public void validate(MultipartFile file) {
        validate(file, DEFAULT_MAX_FILE_SIZE, DEFAULT_MAX_FILE_SIZE_MESSAGE);
    }

    public void validate(MultipartFile file, long maxFileSize, String maxFileSizeMessage) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_FILE_TYPE, "파일이 비어있습니다.");
        }
        if (file.getSize() > maxFileSize) {
            throw new AppException(ErrorCode.FILE_TOO_LARGE, maxFileSizeMessage);
        }
        validateExtension(file.getOriginalFilename());
        validateMagicBytes(file);
    }

    private void validateExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            throw new AppException(ErrorCode.INVALID_FILE_TYPE);
        }
        String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new AppException(ErrorCode.INVALID_FILE_TYPE);
        }
    }

    private void validateMagicBytes(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = is.readNBytes(8);
            if (!isValidMagicBytes(header)) {
                throw new AppException(ErrorCode.INVALID_FILE_TYPE, "파일 형식이 올바르지 않습니다.");
            }
        } catch (AppException e) {
            throw e;
        } catch (IOException e) {
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR);
        }
    }

    private boolean isValidMagicBytes(byte[] header) {
        if (header.length < 4) return false;
        return startsWith(header, MP3_MAGIC)
                || startsWith(header, MP3_ID3)
                || (header.length >= 8 && startsWith(Arrays.copyOfRange(header, 4, 8), MP4_FTYP))
                || startsWith(header, WAV_MAGIC)
                || startsWith(header, WEBM_MAGIC);
    }

    private boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) return false;
        }
        return true;
    }
}
