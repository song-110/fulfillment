package com.example.demo.controller;

import com.example.demo.entity.AdminUser;
import com.example.demo.entity.AdminLog;
import com.example.demo.entity.Waybill;
import com.example.demo.entity.Ticket;
import com.example.demo.entity.LampInfo;
import com.example.demo.repository.AdminUserRepository;
import com.example.demo.repository.AdminLogRepository;
import com.example.demo.repository.WaybillRepository;
import com.example.demo.repository.TicketRepository;
import com.example.demo.repository.LampInfoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private AdminUserRepository adminUserRepository;
    
    @Autowired
    private AdminLogRepository adminLogRepository;
    
    @Autowired
    private WaybillRepository waybillRepository;
    
    @Autowired
    private TicketRepository ticketRepository;
    
    @Autowired
    private LampInfoRepository lampInfoRepository;

    // ==================== 登录接口 ====================
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> request, HttpServletRequest req) {
        String username = request.get("username");
        String password = request.get("password");
        
        Map<String, Object> response = new HashMap<>();
        
        // 从数据库查用户
        Optional<AdminUser> userOpt = adminUserRepository.findByUsername(username);
        if (userOpt.isPresent()) {
            AdminUser user = userOpt.get();
            if (user.getPassword().equals(password) && user.getStatus() == 1) {
                // 更新最后登录时间
                user.setLastLoginTime(LocalDateTime.now());
                adminUserRepository.save(user);
                
                // 记录日志
                AdminLog log = new AdminLog();
                log.setUserId(user.getId());
                log.setUsername(username);
                log.setOperation("登录");
                log.setMethod("POST");
                log.setParams(username);
                log.setIp(req.getRemoteAddr());
                log.setCreatedAt(LocalDateTime.now());
                adminLogRepository.save(log);
                
                response.put("code", 200);
                response.put("msg", "登录成功");
                response.put("data", Map.of(
                    "userId", user.getId(),
                    "username", user.getUsername(),
                    "realName", user.getRealName(),
                    "role", user.getRole()
                ));
                return response;
            }
        }
        
        response.put("code", 401);
        response.put("msg", "用户名或密码错误");
        return response;
    }

    // ==================== 订单管理 ====================
    
    @GetMapping("/orders")
    public Map<String, Object> getOrderList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String orderId,
            @RequestParam(required = false) String status) {
        
        // 简化版：从waybill表获取订单数据（实际应该从订单表查）
        List<Waybill> allWaybills = waybillRepository.findAll();
        
        // 过滤
        List<Map<String, Object>> orderList = new ArrayList<>();
        for (Waybill w : allWaybills) {
            Map<String, Object> order = new HashMap<>();
            order.put("orderId", w.getOrderId());
            order.put("waybillId", w.getWaybillId());
            order.put("status", w.getStatus().toString());
            order.put("createdAt", w.getCreatedAt());
            orderList.add(order);
        }
        
        // 分页
        int start = (page - 1) * size;
        int end = Math.min(start + size, orderList.size());
        List<Map<String, Object>> pageList = orderList.subList(start, end);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", Map.of(
            "total", orderList.size(),
            "list", pageList
        ));
        return response;
    }
    
    @GetMapping("/orders/{orderId}")
    public Map<String, Object> getOrderDetail(@PathVariable String orderId) {
        Optional<Waybill> waybillOpt = waybillRepository.findByOrderId(orderId);
        
        Map<String, Object> response = new HashMap<>();
        if (waybillOpt.isPresent()) {
            Waybill w = waybillOpt.get();
            Map<String, Object> detail = new HashMap<>();
            detail.put("orderId", w.getOrderId());
            detail.put("waybillId", w.getWaybillId());
            detail.put("status", w.getStatus().toString());
            detail.put("createdAt", w.getCreatedAt());
            detail.put("events", w.getEvents());
            response.put("code", 200);
            response.put("data", detail);
        } else {
            response.put("code", 404);
            response.put("msg", "订单不存在");
        }
        return response;
    }

    // ==================== 工单管理 ====================
    
    @GetMapping("/tickets")
    public Map<String, Object> getTicketList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status) {
        
        List<Ticket> allTickets = ticketRepository.findAll();
        
        List<Map<String, Object>> ticketList = new ArrayList<>();
        for (Ticket t : allTickets) {
            Map<String, Object> ticket = new HashMap<>();
            ticket.put("ticketId", t.getTicketId());
            ticket.put("orderId", t.getOrderId());
            ticket.put("reason", t.getReason());
            ticket.put("status", t.getStatus().toString());
            ticket.put("createdAt", t.getCreatedAt());
            ticketList.add(ticket);
        }
        
        int start = (page - 1) * size;
        int end = Math.min(start + size, ticketList.size());
        List<Map<String, Object>> pageList = ticketList.subList(start, end);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", Map.of(
            "total", ticketList.size(),
            "list", pageList
        ));
        return response;
    }
    
    @PutMapping("/tickets/{ticketId}/process")
    public Map<String, Object> processTicket(@PathVariable String ticketId, @RequestBody Map<String, String> request) {
        Optional<Ticket> ticketOpt = ticketRepository.findByTicketId(ticketId);
        
        Map<String, Object> response = new HashMap<>();
        if (ticketOpt.isPresent()) {
            Ticket ticket = ticketOpt.get();
            String newStatus = request.get("status");
            ticket.setStatus(com.example.demo.entity.TicketStatus.valueOf(newStatus));
            ticketRepository.save(ticket);
            response.put("code", 200);
            response.put("msg", "工单已处理");
        } else {
            response.put("code", 404);
            response.put("msg", "工单不存在");
        }
        return response;
    }

    // ==================== 灯具库管理 ====================
    
    @GetMapping("/lamps")
    public Map<String, Object> getLampList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        
        List<LampInfo> allLamps = lampInfoRepository.findAll();
        
        List<Map<String, Object>> lampList = new ArrayList<>();
        for (LampInfo l : allLamps) {
            Map<String, Object> lamp = new HashMap<>();
            lamp.put("sku", l.getSku());
            lamp.put("name", l.getName());
            lamp.put("description", l.getDescription());
            lamp.put("price", l.getPrice());
            lamp.put("recyclePrice", l.getRecyclePrice());
            lampList.add(lamp);
        }
        
        int start = (page - 1) * size;
        int end = Math.min(start + size, lampList.size());
        List<Map<String, Object>> pageList = lampList.subList(start, end);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", Map.of(
            "total", lampList.size(),
            "list", pageList
        ));
        return response;
    }
    
    @PostMapping("/lamps")
    public Map<String, Object> addLamp(@RequestBody LampInfo lamp) {
        lampInfoRepository.save(lamp);
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("msg", "灯具已添加");
        return response;
    }
    
    @PutMapping("/lamps/{sku}")
    public Map<String, Object> updateLamp(@PathVariable String sku, @RequestBody LampInfo lamp) {
        Optional<LampInfo> existingOpt = lampInfoRepository.findById(sku);
        Map<String, Object> response = new HashMap<>();
        if (existingOpt.isPresent()) {
            LampInfo existing = existingOpt.get();
            if (lamp.getName() != null) existing.setName(lamp.getName());
            if (lamp.getDescription() != null) existing.setDescription(lamp.getDescription());
            if (lamp.getPrice() != null) existing.setPrice(lamp.getPrice());
            if (lamp.getRecyclePrice() != null) existing.setRecyclePrice(lamp.getRecyclePrice());
            lampInfoRepository.save(existing);
            response.put("code", 200);
            response.put("msg", "灯具已更新");
        } else {
            response.put("code", 404);
            response.put("msg", "灯具不存在");
        }
        return response;
    }
    
    @DeleteMapping("/lamps/{sku}")
    public Map<String, Object> deleteLamp(@PathVariable String sku) {
        lampInfoRepository.deleteById(sku);
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("msg", "灯具已删除");
        return response;
    }

    // ==================== 数据统计 ====================
    
    @GetMapping("/stats/orders")
    public Map<String, Object> getOrderStats() {
        long totalOrders = waybillRepository.count();
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", Map.of(
            "totalOrders", totalOrders
        ));
        return response;
    }
    
    @GetMapping("/stats/tickets")
    public Map<String, Object> getTicketStats() {
        long totalTickets = ticketRepository.count();
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", Map.of(
            "totalTickets", totalTickets
        ));
        return response;
    }
        // 临时：初始化管理员账号
    @PostMapping("/init")
    public Map<String, Object> initAdmin() {
        AdminUser user = new AdminUser();
        user.setUsername("admin");
        user.setPassword("123456");
        user.setRealName("超级管理员");
        user.setRole("super_admin");
        user.setStatus(1);
        user.setCreatedAt(java.time.LocalDateTime.now());
        adminUserRepository.save(user);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("msg", "管理员账号已创建");
        return response;
    }
}