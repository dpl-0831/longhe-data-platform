package com.agrismart.server.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.LinkedHashMap;
import java.util.Map;

public class ExportTask {
    public String exportNo;
    public String name;
    public String type;
    public String startDate;
    public String endDate;
    public String format;
    public Map<String, Object> filters = new LinkedHashMap<>();
    public String status;
    public int progress;
    public String fileName;
    @JsonIgnore
    public String filePath;
    public String contentType;
    public String createdBy;
    public String createdAt;
    public String completedAt;
    public String expiresAt;
    public String error;
}
