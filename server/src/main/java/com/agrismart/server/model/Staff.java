package com.agrismart.server.model;

import java.util.ArrayList;
import java.util.List;

public class Staff {
    public String staffId;
    public String name;
    public String post;
    public String phone;
    public String status;
    public List<String> parcelIds = new ArrayList<>();
}
