package com.specsense.model.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class Quotation {
    private Long id;
    private String quoteNo;
    private String status;
    private Long customerId;
    private Long ownerId;
    private String ownerName;
    private String customerCompany;
    private String customerContact;
    private String customerEmail;
    private String customerCountry;
    private String customerAddress;
    private String customerPhone;
    private String currency;
    private String incoterm;
    private BigDecimal freight;
    private BigDecimal discount;
    private BigDecimal subtotal;
    private BigDecimal totalAmount;
    private BigDecimal totalCost;
    private BigDecimal grossProfit;
    private BigDecimal grossMargin;
    private String paymentTerms;
    private String deliveryTime;
    private String warranty;
    private Integer validityDays;
    private String remark;
    private List<QuotationItem> items;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime confirmedAt;
}
