package com.lifewear.interceptor;

import com.lifewear.service.ItemService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class TimeDecayInterceptor implements HandlerInterceptor {
    
    @Autowired
    private ItemService itemService;
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getRequestURI();
        
        if (path.startsWith("/api/items")) {
            try {
                itemService.applyTimeDecayToAllItems();
            } catch (Exception e) {
                System.err.println("Time decay calculation failed: " + e.getMessage());
            }
        }
        
        return true;
    }
}
