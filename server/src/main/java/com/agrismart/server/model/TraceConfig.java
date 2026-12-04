package com.agrismart.server.model;

import java.util.ArrayList;
import java.util.List;

public class TraceConfig {
    public String batchNo;
    public List<String> images = new ArrayList<>();
    public String video;
    public String description;
    public String company;
    public boolean published;
    public String updatedAt;
}
