package com.astronity.pos.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import java.lang.reflect.Method;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RequestMapping;

@Configuration
public class OpenApiConfig {

    // Global API Information
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("POS API Documentation")
                        .description("This is the REST API documentation for my Spring Boot application."));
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

    // The version from @GetMapping(version = "v1"), @PostMapping(..., version = "v1") and so on
    private static String versionOf(Method method) {
        RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
        return mapping == null ? "" : mapping.version();
    }
}
