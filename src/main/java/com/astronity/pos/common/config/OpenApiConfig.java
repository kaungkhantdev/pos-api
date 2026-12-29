package com.astronity.pos.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import java.lang.reflect.Method;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RequestMapping;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {
    private static final String BEARER = "bearerAuth";

    // Global API Information
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("POS API Documentation")
                        .description("This is the REST API documentation for my Spring Boot application."))
                .components(new Components()
                        .addSecuritySchemes(BEARER, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    @Bean
    public GroupedOpenApi v1Api() {
        return versionGroup("v1");
    }

    @Bean
    public GroupedOpenApi v2Api() {
        return versionGroup("v2");
    }

    // One Swagger group per API version: "v1" lists every method with version = "v1"
    private static GroupedOpenApi versionGroup(String version) {
        return GroupedOpenApi.builder()
                .group(version)
                .addOpenApiMethodFilter(method -> version.equals(versionOf(method)))
                .build();
    }

    // The method's version if it has one (version = "v2"), otherwise the class's (@RequestMapping(version = "v1"))
    private static String versionOf(Method method) {
        RequestMapping onMethod = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
        if (onMethod != null && !onMethod.version().isEmpty()) {
            return onMethod.version();
        }
        RequestMapping onClass = AnnotatedElementUtils.findMergedAnnotation(method.getDeclaringClass(), RequestMapping.class);
        return onClass == null ? "" : onClass.version();
    }
}
