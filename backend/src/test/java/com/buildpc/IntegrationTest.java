package com.buildpc;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
// Why: every context keeps its own pool, and PostgreSQL allows 100 connections for all of them.
@SpringBootTest(properties = {"outbox.worker.enabled=false", "spring.datasource.hikari.minimum-idle=0",
        "spring.datasource.hikari.idle-timeout=10000"})
@AutoConfigureMockMvc
@Import(ContainersTestConfig.class)
public @interface IntegrationTest {
}
