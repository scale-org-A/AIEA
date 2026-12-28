package com.eduaudit.be.service.audit;

import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class FileService {

    private static final long CHUNK_THRESHOLD_BYTES = 25L * 1024 * 1024; // 25MB
    private static final int CHUNK_DURATION_SECONDS = 600; // 10분
    private static final String TEMP_UPLOAD_DIR_NAME = "edu-audit";

    public boolean needsChunking(Path filePath) {
        try {
            return Files.size(filePath) > CHUNK_THRESHOLD_BYTES;
        } catch (IOException e) {
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR);
        }
    }

    public Path saveMultipartToTemp(MultipartFile file, String filePrefix) {
        try {
            Path tempDir = Path.of(System.getProperty("java.io.tmpdir"), TEMP_UPLOAD_DIR_NAME);
            Files.createDirectories(tempDir);

            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                    ? originalFilename.substring(originalFilename.lastIndexOf('.'))
                    : "";

            Path tempFile = tempDir.resolve(filePrefix + extension);
            file.transferTo(tempFile);
            return tempFile;
        } catch (IOException e) {
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR);
        }
    }

    /**
     * ffmpeg로 오디오를 10분 단위 청크로 분할.
     * ffmpeg가 PATH에 있어야 함.
     */
    public List<Path> splitAudio(Path inputPath, String jobId) {
        Path tempDir = inputPath.getParent();
        List<Path> chunks = new ArrayList<>();
        try {
            // ffmpeg -i input -f segment -segment_time 600 -c copy chunk_%03d.ext
            String inputName = inputPath.getFileName().toString();
            String ext = inputName.contains(".")
                    ? inputName.substring(inputName.lastIndexOf('.'))
                    : ".mp3";
            String pattern = tempDir.resolve(jobId + "_chunk_%03d" + ext).toString();

            ProcessBuilder pb = new ProcessBuilder(
                    "ffmpeg", "-i", inputPath.toString(),
                    "-f", "segment",
                    "-segment_time", String.valueOf(CHUNK_DURATION_SECONDS),
                    "-c", "copy",
                    "-y", pattern
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                log.warn("ffmpeg exited with code {} for job {}", exitCode, jobId);
                throw new AppException(ErrorCode.FILE_PROCESSING_ERROR, "오디오 분할 실패");
            }

            // 생성된 청크 파일 수집
            int idx = 0;
            while (true) {
                Path chunk = tempDir.resolve(String.format(jobId + "_chunk_%03d" + ext, idx));
                if (Files.exists(chunk)) {
                    chunks.add(chunk);
                    idx++;
                } else {
                    break;
                }
            }
            log.info("Split audio into {} chunks for job {}", chunks.size(), jobId);
            return chunks;
        } catch (AppException e) {
            throw e;
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR);
        }
    }

    public void cleanupFiles(List<Path> files) {
        for (Path file : files) {
            try {
                Files.deleteIfExists(file);
                log.debug("Deleted temp file: {}", file);
            } catch (IOException e) {
                log.warn("Failed to delete temp file: {}", file, e);
            }
        }
    }

    public void cleanupFile(Path file) {
        cleanupFiles(List.of(file));
    }
}
