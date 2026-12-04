package com.agrismart.server.model;

import java.util.ArrayList;
import java.util.List;

public class Batch {
    public String batchNo;
    public String product;
    public String parcelId;
    public String parcelName;
    public String harvestDate;
    public double harvestQty;
    public String unit;
    public String operator;
    public List<String> photos = new ArrayList<>();
    public String status;
    public String traceCode;
    public String createdAt;
}
