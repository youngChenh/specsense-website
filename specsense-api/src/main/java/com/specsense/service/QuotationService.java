package com.specsense.service;

import com.specsense.crm.CrmAuth;
import com.specsense.mapper.QuotationMapper;
import com.specsense.model.entity.Quotation;
import com.specsense.model.entity.QuotationItem;
import com.specsense.model.vo.PageResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class QuotationService {
    @Autowired private QuotationMapper mapper;

    public PageResult<List<Quotation>> list(String keyword, String status, int page, int pageSize, CrmAuth.User user) {
        Long ownerId = user.scopedOwnerId();
        int safePage = Math.max(1, page);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        List<Quotation> rows = mapper.search(keyword, status, ownerId, (safePage - 1) * safeSize, safeSize);
        return new PageResult<>(mapper.count(keyword, status, ownerId), safePage, safeSize, rows);
    }

    public Quotation get(Long id, CrmAuth.User user) {
        Quotation q = mapper.findById(id);
        requireAccess(q, user);
        q.setItems(mapper.findItems(id));
        return q;
    }

    @Transactional
    public Quotation create(Quotation q, CrmAuth.User user) {
        q.setId(null);
        q.setQuoteNo(nextNumber());
        q.setStatus("DRAFT");
        q.setOwnerId(user.getUserId());
        calculate(q);
        mapper.insert(q);
        saveItems(q);
        return get(q.getId(), user);
    }

    @Transactional
    public Quotation update(Long id, Quotation q, CrmAuth.User user) {
        Quotation old = mapper.findById(id);
        requireAccess(old, user);
        if (!"DRAFT".equals(old.getStatus())) throw new IllegalArgumentException("Confirmed quotations cannot be modified");
        q.setId(id);
        calculate(q);
        mapper.update(q);
        mapper.deleteItems(id);
        saveItems(q);
        return get(id, user);
    }

    public Quotation confirm(Long id, CrmAuth.User user) {
        requireAccess(mapper.findById(id), user);
        mapper.confirm(id);
        return get(id, user);
    }

    @Transactional
    public Quotation copy(Long id, CrmAuth.User user) {
        Quotation source = get(id, user);
        source.setId(null);
        source.setQuoteNo(null);
        source.setStatus("DRAFT");
        for (QuotationItem item : source.getItems()) {
            item.setId(null);
            item.setQuotationId(null);
        }
        return create(source, user);
    }

    private void saveItems(Quotation q) {
        if (q.getItems() == null) return;
        int order = 0;
        for (QuotationItem item : q.getItems()) {
            item.setId(null);
            item.setQuotationId(q.getId());
            item.setSortOrder(order++);
            item.setLineTotal(lineTotal(item));
            mapper.insertItem(item);
        }
    }

    private void calculate(Quotation q) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal cost = BigDecimal.ZERO;
        if (q.getItems() != null) for (QuotationItem item : q.getItems()) {
            BigDecimal line = lineTotal(item);
            item.setLineTotal(line);
            subtotal = subtotal.add(line);
            cost = cost.add(n(item.getPurchaseCost()).multiply(n(item.getQuantity())));
        }
        BigDecimal total = subtotal.add(n(q.getFreight())).subtract(n(q.getDiscount())).max(BigDecimal.ZERO);
        BigDecimal profit = total.subtract(cost).subtract(n(q.getFreight()));
        q.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        q.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
        q.setTotalCost(cost.setScale(2, RoundingMode.HALF_UP));
        q.setGrossProfit(profit.setScale(2, RoundingMode.HALF_UP));
        q.setGrossMargin(total.signum() == 0 ? BigDecimal.ZERO : profit.multiply(new BigDecimal("100")).divide(total, 2, RoundingMode.HALF_UP));
        if (q.getCurrency() == null) q.setCurrency("USD");
        if (q.getIncoterm() == null) q.setIncoterm("FOB");
        if (q.getValidityDays() == null) q.setValidityDays(30);
    }

    private BigDecimal lineTotal(QuotationItem item) {
        BigDecimal rate = BigDecimal.ONE.subtract(n(item.getDiscountRate()).divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP));
        return n(item.getQuantity()).multiply(n(item.getUnitPrice())).multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal n(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }

    private String nextNumber() {
        return "QT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private void requireAccess(Quotation q, CrmAuth.User user) {
        if (q == null) throw new IllegalArgumentException("Quotation not found");
        if (!user.isManager() && (q.getOwnerId() == null || !q.getOwnerId().equals(user.getUserId()))) {
            throw new CrmAuth.AuthException(403, "No access to this quotation");
        }
    }
}
