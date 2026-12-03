package com.specsense.controller;

import com.specsense.crm.CrmAuth;
import com.specsense.model.entity.Quotation;
import com.specsense.model.vo.PageResult;
import com.specsense.model.vo.Result;
import com.specsense.service.QuotationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/api/admin/quotations")
public class QuotationController {
    @Autowired private QuotationService service;
    @Autowired private CrmAuth auth;

    @GetMapping
    public Result<PageResult<List<Quotation>>> list(@RequestParam(required=false) String keyword,
            @RequestParam(required=false) String status, @RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="20") int pageSize, HttpServletRequest request) {
        try { return Result.success(service.list(keyword, status, page, pageSize, auth.requireUser(request))); }
        catch (Exception e) { return (Result) fail(e); }
    }

    @GetMapping("/{id}")
    public Result<Quotation> get(@PathVariable Long id, HttpServletRequest request) {
        try { return Result.success(service.get(id, auth.requireUser(request))); }
        catch (Exception e) { return (Result) fail(e); }
    }

    @PostMapping
    public Result<Quotation> create(@RequestBody Quotation q, HttpServletRequest request) {
        try { return Result.success(service.create(q, auth.requireUser(request))); }
        catch (Exception e) { return (Result) fail(e); }
    }

    @PutMapping("/{id}")
    public Result<Quotation> update(@PathVariable Long id, @RequestBody Quotation q, HttpServletRequest request) {
        try { return Result.success(service.update(id, q, auth.requireUser(request))); }
        catch (Exception e) { return (Result) fail(e); }
    }

    @PostMapping("/{id}/confirm")
    public Result<Quotation> confirm(@PathVariable Long id, HttpServletRequest request) {
        try { return Result.success(service.confirm(id, auth.requireUser(request))); }
        catch (Exception e) { return (Result) fail(e); }
    }

    @PostMapping("/{id}/copy")
    public Result<Quotation> copy(@PathVariable Long id, HttpServletRequest request) {
        try { return Result.success(service.copy(id, auth.requireUser(request))); }
        catch (Exception e) { return (Result) fail(e); }
    }

    private Result<?> fail(Exception e) {
        if (e instanceof CrmAuth.AuthException) {
            CrmAuth.AuthException ae = (CrmAuth.AuthException)e;
            return Result.error(ae.getCode(), ae.getMessage());
        }
        return Result.error(400, e.getMessage());
    }
}
