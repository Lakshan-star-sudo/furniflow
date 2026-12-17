
package com.furniflow.config;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .authorizeHttpRequests(auth -> auth

                // Allow Spring Boot error handling
                .dispatcherTypeMatchers(DispatcherType.ERROR)
                    .permitAll()

                // Current logged-in user: role and identity for web/mobile apps
                .requestMatchers(HttpMethod.GET, "/api/auth/me")
                    .authenticated()

                // Sales and admins schedule deliveries; response excludes password hashes
                .requestMatchers(HttpMethod.GET, "/api/staff/active-drivers")
                    .hasAnyRole("ADMIN", "SALES_STAFF")

                // All persistent staff-management operations are administrator-only.
                .requestMatchers("/api/users", "/api/users/**")
                    .hasRole("ADMIN")

                // ADMIN: Register users
                .requestMatchers("/api/auth/register")
                    .hasRole("ADMIN")

                // Sales staff may read only sales and delivery reports, not company finance or raw material data.
                .requestMatchers(HttpMethod.GET, "/api/reports/sales", "/api/reports/delivery").hasAnyRole("ADMIN", "SALES_STAFF")
                // GPS data is restricted to active assignments and dispatch staff.
                .requestMatchers(HttpMethod.GET, "/api/tracking/active").hasAnyRole("ADMIN", "SALES_STAFF")
                .requestMatchers(HttpMethod.POST, "/api/tracking/*/location", "/api/tracking/*/stop").hasRole("DELIVERY_DRIVER")
                .requestMatchers("/api/tracking/**").denyAll()
                // Other read-only company-wide reports.
                .requestMatchers(HttpMethod.GET, "/api/reports/*").hasRole("ADMIN")
                .requestMatchers("/api/reports", "/api/reports/**").denyAll()

                // ADMIN: Dashboard reports
                .requestMatchers("/api/dashboard/**")
                    .hasRole("ADMIN")

                // ADMIN / SALES: Assign delivery drivers
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/deliveries/*/assign-driver/*"
                )
                    .hasAnyRole("ADMIN", "SALES_STAFF")

                // DRIVER: Update assigned delivery status
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/deliveries/*/my-status"
                )
                    .hasRole("DELIVERY_DRIVER")

                // DRIVER: View own assigned deliveries
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/deliveries/my"
                )
                    .hasRole("DELIVERY_DRIVER")

                .requestMatchers(HttpMethod.PUT, "/api/deliveries/*/schedule")
                    .hasAnyRole("ADMIN", "SALES_STAFF")

                // Sales may schedule and read deliveries, never change dispatch status via generic PUT.
                .requestMatchers(HttpMethod.GET, "/api/deliveries", "/api/deliveries/**")
                    .hasAnyRole("ADMIN", "SALES_STAFF")
                .requestMatchers(HttpMethod.POST, "/api/deliveries")
                    .hasAnyRole("ADMIN", "SALES_STAFF")
                .requestMatchers(HttpMethod.GET, "/api/order-timeline/*")
                    .hasAnyRole("ADMIN", "SALES_STAFF")
                .requestMatchers("/api/order-timeline/**").denyAll()

                // ADMIN: All other delivery operations
                .requestMatchers(
                    "/api/deliveries",
                    "/api/deliveries/**"
                )
                    .hasRole("ADMIN")

                // Work-order material issues: QA can inspect, only production leadership can issue.
                .requestMatchers(HttpMethod.GET, "/api/material-issues/**")
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER", "QUALITY_SUPERVISOR")
                .requestMatchers("/api/material-issues/**")
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER")

                // BOM requirements are manufacturing planning data, not public product details.
                .requestMatchers(HttpMethod.GET, "/api/bom/**")
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER", "QUALITY_SUPERVISOR")
                .requestMatchers("/api/bom/**")
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER")

                // Production / quality may read order line items for work-order planning
                .requestMatchers(HttpMethod.GET, "/api/order-products", "/api/order-products/**")
                    .hasAnyRole("ADMIN", "SALES_STAFF", "PRODUCTION_MANAGER", "QUALITY_SUPERVISOR")

                // Atomic sales order creation, including its furniture lines
                .requestMatchers("/api/sales-orders/**")
                    .hasAnyRole("ADMIN", "SALES_STAFF")

                .requestMatchers(HttpMethod.POST, "/api/purchasing/orders/*/approve", "/api/purchasing/orders/*/cancel").hasRole("ADMIN")
                .requestMatchers("/api/purchasing/**").hasAnyRole("ADMIN", "PRODUCTION_MANAGER")
                .requestMatchers("/api/lifecycle/**").hasRole("ADMIN")
                .requestMatchers("/api/production/control/**").hasAnyRole("ADMIN", "PRODUCTION_MANAGER")

                // Production managers convert confirmed sales orders into manufacturing plans
                .requestMatchers(HttpMethod.POST, "/api/production/plans/from-order/*")
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER")

                .requestMatchers(HttpMethod.GET, "/api/production/finished-goods/received-items")
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER", "QUALITY_SUPERVISOR")

                .requestMatchers(HttpMethod.POST, "/api/production/final-inspection/prepare/*")
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER")

                // Production release uses final-QA guard and a unique receipt record
                .requestMatchers(HttpMethod.POST, "/api/production/finished-goods/receive/*")
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER")

                // Financial and approved-document history must not be deleted by sales staff
                .requestMatchers(HttpMethod.DELETE, "/api/customers/**")
    .hasAnyRole("ADMIN", "SALES_STAFF")

.requestMatchers(HttpMethod.DELETE, "/api/quotations/**",
    "/api/order-products/**", "/api/orders/**", "/api/invoices/**", "/api/payments/**")
    .hasRole("ADMIN")

                // Financial management
                .requestMatchers(
                    "/api/invoices",
                    "/api/invoices/**",
                    "/api/payments",
                    "/api/payments/**"
                )
                    .hasAnyRole("ADMIN", "SALES_STAFF")

                // Sales management
                .requestMatchers(
                    "/api/customers",
                    "/api/customers/**",
                    "/api/quotations",
                    "/api/quotations/**",
                    "/api/order-products",
                    "/api/order-products/**"
                )
                    .hasAnyRole("ADMIN", "SALES_STAFF")

                // Drivers see order information only through their own assigned delivery view.
                // Never expose the complete sales-order collection or arbitrary order IDs.
                // Orders: Read access
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/orders",
                    "/api/orders/**"
                )
                    .hasAnyRole(
                        "ADMIN",
                        "SALES_STAFF",
                        "PRODUCTION_MANAGER"
                    )

                // Orders: Management
                .requestMatchers(
                    "/api/orders",
                    "/api/orders/**"
                )
                    .hasAnyRole("ADMIN", "SALES_STAFF")

                // Production work-order tree: read-only for relevant roles
                .requestMatchers(HttpMethod.GET, "/api/production/overview")
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER", "QUALITY_SUPERVISOR")

                // Production: Read access
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/work-orders",
                    "/api/work-orders/**",
                    "/api/work-order-items",
                    "/api/work-order-items/**",
                    "/api/jobs",
                    "/api/jobs/**",
                    "/api/production-stages",
                    "/api/production-stages/**"
                )
                    .hasAnyRole(
                        "ADMIN",
                        "PRODUCTION_MANAGER",
                        "QUALITY_SUPERVISOR"
                    )

                // Production: Management
                .requestMatchers(
                    "/api/work-orders",
                    "/api/work-orders/**",
                    "/api/work-order-items",
                    "/api/work-order-items/**",
                    "/api/jobs",
                    "/api/jobs/**",
                    "/api/production-stages",
                    "/api/production-stages/**"
                )
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER")

                // Safe migration command for previously recorded failed inspections.
                .requestMatchers(HttpMethod.POST, "/api/quality-reworks/recover-legacy-failures")
                    .hasRole("ADMIN")

                // Quality rework: production staff complete corrective tasks; QA reviews history.
                .requestMatchers(HttpMethod.GET, "/api/quality-reworks", "/api/quality-reworks/**")
                    .hasAnyRole("ADMIN", "QUALITY_SUPERVISOR", "PRODUCTION_MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/quality-reworks/*/complete")
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER")
                .requestMatchers("/api/quality-reworks/**")
                    .denyAll()

                // Only QA supervisors and admins can record or change inspections
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/quality-checks",
                    "/api/quality-checks/**"
                )
                    .hasAnyRole("ADMIN", "QUALITY_SUPERVISOR", "PRODUCTION_MANAGER")

                // Quality inspections (write)
                .requestMatchers(
                    "/api/quality-checks",
                    "/api/quality-checks/**"
                )
                    .hasAnyRole("ADMIN", "QUALITY_SUPERVISOR")

                // Stock reservation and physical location controls.
                .requestMatchers(HttpMethod.GET,"/api/location-inventory", "/api/location-inventory/**").hasAnyRole("ADMIN","SALES_STAFF","PRODUCTION_MANAGER")
                .requestMatchers(HttpMethod.POST,"/api/location-inventory/transfer").hasAnyRole("ADMIN","PRODUCTION_MANAGER")
                .requestMatchers(HttpMethod.POST,"/api/location-inventory/reserve/*").hasAnyRole("ADMIN","SALES_STAFF","PRODUCTION_MANAGER")
                .requestMatchers(HttpMethod.POST,"/api/location-inventory/cancel/*").hasRole("ADMIN")
                .requestMatchers("/api/location-inventory/**").denyAll()
                .requestMatchers(HttpMethod.GET,"/api/materials", "/api/materials/**").hasAnyRole("ADMIN","PRODUCTION_MANAGER","QUALITY_SUPERVISOR")
                .requestMatchers(HttpMethod.GET,"/api/showrooms", "/api/showrooms/**").hasAnyRole("ADMIN","SALES_STAFF","PRODUCTION_MANAGER")
                .requestMatchers("/api/showrooms", "/api/showrooms/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET,"/api/warehouses", "/api/warehouses/**").hasAnyRole("ADMIN","PRODUCTION_MANAGER")
                .requestMatchers("/api/warehouses", "/api/warehouses/**").hasRole("ADMIN")
                // Sales may post verified finished-goods movements only; existing reservation guards apply.
                .requestMatchers(HttpMethod.POST, "/api/product-stock-movements")
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER", "SALES_STAFF")
                // Product master deletion is administrator-only.
                .requestMatchers(HttpMethod.DELETE, "/api/products/**", "/api/products")
                    .hasRole("ADMIN")

                // Inventory and suppliers
                .requestMatchers(
                    "/api/materials",
                    "/api/materials/**",
                    "/api/warehouses",
                    "/api/warehouses/**",
                    "/api/stock-movements",
                    "/api/stock-movements/**",
                    "/api/product-stock-movements",
                    "/api/product-stock-movements/**",
                    "/api/suppliers",
                    "/api/suppliers/**",
                    "/api/supplier-materials",
                    "/api/supplier-materials/**"
                )
                    .hasAnyRole("ADMIN", "PRODUCTION_MANAGER")

                // Demonstration product seeding is an ADMIN-only action
                .requestMatchers(HttpMethod.POST, "/api/products/demo-seed")
                    .hasRole("ADMIN")

                // Products: All authenticated staff can view
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/products",
                    "/api/products/**"
                )
                    .authenticated()

                // Products and showrooms: Management
                .requestMatchers(
                    "/api/products",
                    "/api/products/**",
                    "/api/showrooms",
                    "/api/showrooms/**"
                )
                    .hasAnyRole("ADMIN", "SALES_STAFF")

                // Deny all other requests
                .anyRequest().denyAll()
            )

            .httpBasic(basic -> {});

        return http.build();
    }
}
