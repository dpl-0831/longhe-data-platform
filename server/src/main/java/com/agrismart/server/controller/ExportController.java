package com.agrismart.server.controller;

import com.agrismart.server.common.ApiResponse;
import com.agrismart.server.common.PageResult;
import com.agrismart.server.dto.Requests;
import com.agrismart.server.model.ExportTask;
import com.agrismart.server.service.ExportService;
import com.agrismart.server.service.ExportService.ExportDownload;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ExportController {

    private final ExportService service;

    public ExportController(ExportService service) {
        this.service = service;
    }

    @PostMapping("/export-tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Map<String, Object>> createTask(
            @Valid @RequestBody Requests.ExportTaskCreate request,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            HttpServletRequest httpRequest) {
        String username = String.valueOf(httpRequest.getAttribute("username"));
        ExportTask task = service.createTask(request, key, username);
        return ApiResponse.ok(service.getTask(task.exportNo), "导出任务已创建");
    }

    @GetMapping("/export-tasks")
    public ApiResponse<PageResult<Map<String, Object>>> listTasks(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.listTasks(status, type, sort, page, size));
    }

    @GetMapping("/export-tasks/{exportNo}")
    public ApiResponse<Map<String, Object>> getTask(@PathVariable String exportNo) {
        return ApiResponse.ok(service.getTask(exportNo));
    }

    @GetMapping("/export-tasks/{exportNo}/download")
    public ResponseEntity<Resource> download(@PathVariable String exportNo) {
        ExportDownload download = service.download(exportNo);
        Resource resource = new FileSystemResource(download.path());
        String fileName = download.fileName() == null || download.fileName().isBlank()
                ? download.downloadName() : download.fileName();
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8)
                .replace("+", "%20");
        MediaType mediaType = download.contentType() == null || download.contentType().isBlank()
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(download.contentType());
        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(download.path().toFile().length())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + download.downloadName() + "\"; filename*=UTF-8''" + encoded)
                .body(resource);
    }
}
