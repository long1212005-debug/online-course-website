package com.soa.api_gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.handler.predicate.PathRoutePredicateFactory;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.support.GenericApplicationContext;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class GatewayRoutesConfigTest {

    @Test
    void customRouteLocator_registersAllSixMicroserviceRoutes() {
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean(PathRoutePredicateFactory.class, PathRoutePredicateFactory::new);
        context.refresh();

        RouteLocatorBuilder builder = new RouteLocatorBuilder(context);
        GatewayRoutesConfig config = new GatewayRoutesConfig();

        RouteLocator locator = config.customRouteLocator(builder);
        List<Route> routes = locator.getRoutes().collectList().block();

        assertNotNull(routes);
        assertEquals(6, routes.size());

        Set<String> routeIds = routes.stream().map(Route::getId).collect(Collectors.toSet());
        assertTrue(routeIds.contains("user-service-direct"));
        assertTrue(routeIds.contains("course-service-api-direct"));
        assertTrue(routeIds.contains("course-service-static-direct"));
        assertTrue(routeIds.contains("payment-service-direct"));
        assertTrue(routeIds.contains("enrollment-service-direct"));
        assertTrue(routeIds.contains("notification-service-direct"));

        context.close();
    }
}
