package com.specsense.model.entity;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class QuotationItem {
    private Long id;
    private Long quotationId;
    private Long productId;
    private String productName;
    private String model;
    private String specification;
    private String imageUrl;
    private BigDecimal quantity;
    private BigDecimal unitPrice;
    private BigDecimal discountRate;
    private BigDecimal purchaseCost;
    private BigDecimal lineTotal;
    private Integer sortOrder;
    private String remark;
}
