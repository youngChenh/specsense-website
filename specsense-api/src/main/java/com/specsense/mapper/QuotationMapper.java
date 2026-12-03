package com.specsense.mapper;

import com.specsense.model.entity.Quotation;
import com.specsense.model.entity.QuotationItem;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface QuotationMapper {
    @Select({"<script>",
            "SELECT q.*, u.username AS ownerName FROM quotation q LEFT JOIN admin_user u ON q.owner_id=u.id WHERE 1=1",
            "<if test='ownerId != null'> AND q.owner_id=#{ownerId}</if>",
            "<if test='status != null and status != \"\"'> AND q.status=#{status}</if>",
            "<if test='keyword != null and keyword != \"\"'> AND (q.quote_no LIKE CONCAT('%',#{keyword},'%') OR q.customer_company LIKE CONCAT('%',#{keyword},'%') OR q.customer_contact LIKE CONCAT('%',#{keyword},'%'))</if>",
            "ORDER BY q.updated_at DESC LIMIT #{offset},#{pageSize}",
            "</script>"})
    List<Quotation> search(@Param("keyword") String keyword, @Param("status") String status,
                           @Param("ownerId") Long ownerId, @Param("offset") int offset,
                           @Param("pageSize") int pageSize);

    @Select({"<script>", "SELECT COUNT(*) FROM quotation q WHERE 1=1",
            "<if test='ownerId != null'> AND q.owner_id=#{ownerId}</if>",
            "<if test='status != null and status != \"\"'> AND q.status=#{status}</if>",
            "<if test='keyword != null and keyword != \"\"'> AND (q.quote_no LIKE CONCAT('%',#{keyword},'%') OR q.customer_company LIKE CONCAT('%',#{keyword},'%') OR q.customer_contact LIKE CONCAT('%',#{keyword},'%'))</if>",
            "</script>"})
    long count(@Param("keyword") String keyword, @Param("status") String status, @Param("ownerId") Long ownerId);

    @Select("SELECT q.*, u.username AS ownerName FROM quotation q LEFT JOIN admin_user u ON q.owner_id=u.id WHERE q.id=#{id}")
    Quotation findById(@Param("id") Long id);

    @Select("SELECT * FROM quotation_item WHERE quotation_id=#{quotationId} ORDER BY sort_order,id")
    List<QuotationItem> findItems(@Param("quotationId") Long quotationId);

    @Insert("INSERT INTO quotation (quote_no,status,customer_id,owner_id,customer_company,customer_contact,customer_email,customer_country,customer_address,customer_phone,currency,incoterm,freight,discount,subtotal,total_amount,total_cost,gross_profit,gross_margin,payment_terms,delivery_time,warranty,validity_days,remark) VALUES (#{quoteNo},#{status},#{customerId},#{ownerId},#{customerCompany},#{customerContact},#{customerEmail},#{customerCountry},#{customerAddress},#{customerPhone},#{currency},#{incoterm},#{freight},#{discount},#{subtotal},#{totalAmount},#{totalCost},#{grossProfit},#{grossMargin},#{paymentTerms},#{deliveryTime},#{warranty},#{validityDays},#{remark})")
    @Options(useGeneratedKeys=true,keyProperty="id")
    int insert(Quotation q);

    @Update("UPDATE quotation SET customer_id=#{customerId},customer_company=#{customerCompany},customer_contact=#{customerContact},customer_email=#{customerEmail},customer_country=#{customerCountry},customer_address=#{customerAddress},customer_phone=#{customerPhone},currency=#{currency},incoterm=#{incoterm},freight=#{freight},discount=#{discount},subtotal=#{subtotal},total_amount=#{totalAmount},total_cost=#{totalCost},gross_profit=#{grossProfit},gross_margin=#{grossMargin},payment_terms=#{paymentTerms},delivery_time=#{deliveryTime},warranty=#{warranty},validity_days=#{validityDays},remark=#{remark} WHERE id=#{id} AND status='DRAFT'")
    int update(Quotation q);

    @Update("UPDATE quotation SET status='CONFIRMED', confirmed_at=NOW() WHERE id=#{id} AND status='DRAFT'")
    int confirm(@Param("id") Long id);

    @Delete("DELETE FROM quotation_item WHERE quotation_id=#{quotationId}")
    int deleteItems(@Param("quotationId") Long quotationId);

    @Insert("INSERT INTO quotation_item (quotation_id,product_id,product_name,model,specification,image_url,quantity,unit_price,discount_rate,purchase_cost,line_total,sort_order,remark) VALUES (#{quotationId},#{productId},#{productName},#{model},#{specification},#{imageUrl},#{quantity},#{unitPrice},#{discountRate},#{purchaseCost},#{lineTotal},#{sortOrder},#{remark})")
    @Options(useGeneratedKeys=true,keyProperty="id")
    int insertItem(QuotationItem item);
}
