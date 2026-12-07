package com.agrismart.server.model;

import java.util.List;

public class LedgerRecord {
    public String recordNo;
    public String planNo;
    public String taskNo;
    public String parcelId;
    public String parcelName;
    public String crop;
    public String workType;
    public String content;
    public String operator;
    public String workDate;
    public String material;
    public double quantity;
    public String unit;
    public String remark;
    public List<String> photos = List.of();
}
